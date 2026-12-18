package com.portal.service;

import com.portal.dto.PortalDtos.SkillClassRequest;
import com.portal.entity.*;
import com.portal.repository.*;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SkillClassService {
    private final UserRepository users;
    private final CompanyRepository companies;
    private final CollegeRepository colleges;
    private final StudentRepository students;
    private final SkillRepository skills;
    private final StudentSkillRepository studentSkills;
    private final SkillClassRepository skillClasses;
    private final SkillClassEnrollmentRepository enrollments;
    private final PortalService portalService;

    public SkillClassService(UserRepository users, CompanyRepository companies, StudentRepository students,
            SkillRepository skills, StudentSkillRepository studentSkills,
            SkillClassRepository skillClasses, SkillClassEnrollmentRepository enrollments,
            PortalService portalService) {
        this(users, companies, null, students, skills, studentSkills, skillClasses, enrollments, portalService);
    }

    @Autowired
    public SkillClassService(UserRepository users, CompanyRepository companies, CollegeRepository colleges,
            StudentRepository students, SkillRepository skills, StudentSkillRepository studentSkills,
            SkillClassRepository skillClasses, SkillClassEnrollmentRepository enrollments,
            PortalService portalService) {
        this.users = users;
        this.companies = companies;
        this.colleges = colleges;
        this.students = students;
        this.skills = skills;
        this.studentSkills = studentSkills;
        this.skillClasses = skillClasses;
        this.enrollments = enrollments;
        this.portalService = portalService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listSkillClasses(Long userId) {
        User u = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
        Long studentId = "STUDENT".equals(u.role)
                ? students.findByUser_Id(userId).map(s -> s.id).orElse(null) : null;
        Long companyId = "COMPANY".equals(u.role)
                ? companies.findByUser_Id(userId).map(c -> c.id).orElse(null) : null;
        Long collegeId = ("COLLEGE".equals(u.role) && colleges != null)
                ? colleges.findByUser_Id(userId).map(c -> c.id).orElse(null) : null;

        List<SkillClass> all = skillClasses.findAllByOrderByScheduleDateAsc();
        List<Map<String, Object>> result = new ArrayList<>();
        for (SkillClass sc : all) {
            Optional<SkillClassEnrollment> myEnrollment = studentId == null
                    ? Optional.empty()
                    : enrollments.findBySkillClass_IdAndStudent_Id(sc.id, studentId);
            List<SkillClassEnrollment> classEnrollments = enrollments.findBySkillClass_Id(sc.id);
            long attendedCount = classEnrollments.stream().filter(e -> e.attended).count();
            boolean owned = (companyId != null && sc.company != null && companyId.equals(sc.company.id))
                    || (collegeId != null && sc.college != null && collegeId.equals(sc.college.id));
            result.add(classView(sc, owned, classEnrollments.size(), attendedCount, myEnrollment.orElse(null)));
        }
        return result;
    }

    @Transactional
    public Map<String, Object> createSkillClass(Long hostUserId, SkillClassRequest request) {
        User host = users.findById(hostUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
        if (!"COMPANY".equals(host.role) && !"COLLEGE".equals(host.role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only colleges and companies can host virtual classes");
        }

        SkillClass sc = new SkillClass();
        if ("COMPANY".equals(host.role)) {
            Company company = companies.findByUser_Id(hostUserId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company profile not found"));
            sc.company = company;
            sc.hostRole = "COMPANY";
            sc.organizationName = company.companyName;
        } else {
            if (colleges == null) throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "College repository unavailable");
            College college = colleges.findByUser_Id(hostUserId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "College profile not found"));
            sc.college = college;
            sc.hostRole = "COLLEGE";
            sc.organizationName = college.collegeName;
        }

        applyRequestFields(sc, request);
        SkillClass saved = skillClasses.save(sc);

        students.findAll().stream().limit(40).forEach(s ->
                portalService.pushNotification(s.user,
                        "New virtual class: '" + saved.title + "' (" + saved.skillName + ") by " + saved.organizationName + "."));

        return classView(saved, true, 0L, 0L, null);
    }

    @Transactional
    public Map<String, Object> updateSkillClass(Long hostUserId, Long classId, SkillClassRequest request) {
        SkillClass sc = skillClasses.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Virtual class not found"));
        ensureOwner(hostUserId, sc);
        applyRequestFields(sc, request);
        SkillClass saved = skillClasses.save(sc);
        List<SkillClassEnrollment> list = enrollments.findBySkillClass_Id(saved.id);
        long attendedCount = list.stream().filter(e -> e.attended).count();
        return classView(saved, true, list.size(), attendedCount, null);
    }

    @Transactional
    public Map<String, Object> deleteSkillClass(Long hostUserId, Long classId) {
        SkillClass sc = skillClasses.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Virtual class not found"));
        ensureOwner(hostUserId, sc);
        enrollments.deleteAll(enrollments.findBySkillClass_Id(sc.id));
        skillClasses.delete(sc);
        return Map.of("deleted", true, "id", classId);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listClassRegistrations(Long hostUserId, Long classId) {
        SkillClass sc = skillClasses.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Virtual class not found"));
        ensureOwner(hostUserId, sc);
        return enrollments.findBySkillClass_Id(sc.id).stream().map(e -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("enrollmentId", e.id);
            row.put("studentId", e.student.id);
            row.put("studentName", e.student.fullName);
            row.put("rollNumber", e.student.rollNumber);
            row.put("branch", e.student.branch);
            row.put("status", e.status);
            row.put("attended", e.attended);
            row.put("attendedAt", e.attendedAt);
            row.put("enrolledAt", e.enrolledAt);
            return row;
        }).toList();
    }

    @Transactional
    public Map<String, Object> enrollInClass(Long studentUserId, Long classId) {
        Student student = students.findByUser_Id(studentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found"));
        SkillClass sc = skillClasses.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Virtual class not found"));
        if (enrollments.findBySkillClass_IdAndStudent_Id(sc.id, student.id).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already registered for this virtual class");
        }
        long currentCount = enrollments.countBySkillClass_Id(sc.id);
        if (sc.maxSeats != null && currentCount >= sc.maxSeats) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This virtual class has reached maximum seats");
        }

        SkillClassEnrollment e = new SkillClassEnrollment();
        e.skillClass = sc;
        e.student = student;
        e.status = "ENROLLED";
        SkillClassEnrollment saved = enrollments.save(e);

        User hostUser = sc.company != null ? sc.company.user : (sc.college != null ? sc.college.user : null);
        if (hostUser != null) {
            portalService.pushNotification(hostUser,
                    student.fullName + " registered for virtual class '" + sc.title + "'.");
        }
        return Map.of("id", saved.id, "skillClassId", sc.id, "status", saved.status, "attended", saved.attended);
    }

    @Transactional
    public Map<String, Object> joinClass(Long studentUserId, Long classId) {
        Student student = students.findByUser_Id(studentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found"));
        SkillClass sc = skillClasses.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Virtual class not found"));

        SkillClassEnrollment e = enrollments.findBySkillClass_IdAndStudent_Id(sc.id, student.id)
                .orElseGet(() -> {
                    long currentCount = enrollments.countBySkillClass_Id(sc.id);
                    if (sc.maxSeats != null && currentCount >= sc.maxSeats) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "This virtual class has reached maximum seats");
                    }
                    SkillClassEnrollment created = new SkillClassEnrollment();
                    created.skillClass = sc;
                    created.student = student;
                    created.status = "ENROLLED";
                    return created;
                });

        e.attended = true;
        if (e.attendedAt == null) e.attendedAt = Instant.now();
        enrollments.save(e);

        return Map.of(
                "skillClassId", sc.id,
                "title", sc.title,
                "platform", sc.platform == null ? "Online Classroom" : sc.platform,
                "meetingLinkOrVenue", sc.meetingLinkOrVenue == null ? "" : sc.meetingLinkOrVenue,
                "attended", true,
                "attendedAt", e.attendedAt
        );
    }

    @Transactional
    public Map<String, Object> completeClass(Long studentUserId, Long classId) {
        Student student = students.findByUser_Id(studentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found"));
        SkillClass sc = skillClasses.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Virtual class not found"));
        SkillClassEnrollment e = enrollments.findBySkillClass_IdAndStudent_Id(sc.id, student.id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Register or join this virtual class first"));
        e.status = "COMPLETED";
        e.attended = true;
        if (e.attendedAt == null) e.attendedAt = Instant.now();
        e.completedAt = Instant.now();
        enrollments.save(e);

        String skillName = sc.skillName.trim();
        String category = sc.category;
        Skill skill = skills.findByNameIgnoreCaseAndCategoryIgnoreCase(skillName, category)
                .orElseGet(() -> {
                    Skill created = new Skill();
                    created.name = skillName;
                    created.category = category;
                    return skills.save(created);
                });
        if (!studentSkills.existsByStudent_IdAndSkill_Id(student.id, skill.id)) {
            StudentSkill ss = new StudentSkill();
            ss.student = student;
            ss.skill = skill;
            ss.proficiency = "INTERMEDIATE";
            studentSkills.save(ss);
        }
        portalService.pushNotification(student.user,
                "Completed virtual class '" + sc.title + "'. '" + skill.name + "' is now in your student profile!");
        return Map.of("id", e.id, "skillClassId", sc.id, "status", e.status, "attended", e.attended, "addedSkill", skill.name);
    }

    private void applyRequestFields(SkillClass sc, SkillClassRequest request) {
        String category = request.category().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("TECHNICAL", "SOFT").contains(category)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category must be TECHNICAL or SOFT");
        }
        String mode = request.mode().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ONLINE", "ONSITE").contains(mode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mode must be ONLINE or ONSITE");
        }
        String status = (request.classStatus() == null || request.classStatus().isBlank())
                ? "UPCOMING" : request.classStatus().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("UPCOMING", "ONGOING", "COMPLETED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Class status must be UPCOMING, ONGOING, or COMPLETED");
        }

        sc.title = request.title().trim();
        sc.skillName = request.skillName().trim();
        sc.category = category;
        sc.instructorName = request.instructorName().trim();
        sc.scheduleDate = request.scheduleDate();
        sc.duration = request.duration().trim();
        sc.mode = mode;
        sc.platform = (request.platform() == null || request.platform().isBlank()) ? "Google Meet" : request.platform().trim();
        sc.meetingLinkOrVenue = cleanUrlOrText(request.meetingLinkOrVenue());
        sc.materialUrl = cleanHttpUrl(request.materialUrl(), "Learning material URL");
        sc.recordingUrl = cleanHttpUrl(request.recordingUrl(), "Recorded class URL");
        sc.classStatus = status;
        sc.description = request.description().trim();
        sc.maxSeats = request.maxSeats();
    }

    private void ensureOwner(Long hostUserId, SkillClass sc) {
        User u = users.findById(hostUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
        boolean ok = false;
        if ("COMPANY".equals(u.role) && sc.company != null) {
            ok = companies.findByUser_Id(hostUserId).map(c -> c.id.equals(sc.company.id)).orElse(false);
        } else if ("COLLEGE".equals(u.role) && sc.college != null && colleges != null) {
            ok = colleges.findByUser_Id(hostUserId).map(c -> c.id.equals(sc.college.id)).orElse(false);
        }
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only manage virtual classes created by your organization");
        }
    }

    private static String cleanUrlOrText(String val) {
        if (val == null || val.isBlank()) return null;
        return val.trim();
    }

    private static String cleanHttpUrl(String val, String label) {
        if (val == null || val.isBlank()) return null;
        String t = val.trim();
        if (!t.startsWith("https://") && !t.startsWith("http://")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " must start with https:// or http://");
        }
        return t;
    }

    private Map<String, Object> classView(SkillClass sc, boolean owned, long enrolledCount, long attendedCount,
            SkillClassEnrollment myEnrollment) {
        String orgName = sc.organizationName != null && !sc.organizationName.isBlank()
                ? sc.organizationName
                : (sc.company != null ? sc.company.companyName : (sc.college != null ? sc.college.collegeName : "Organization"));
        String status = sc.classStatus == null || sc.classStatus.isBlank() ? "UPCOMING" : sc.classStatus;

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", sc.id);
        row.put("hostRole", sc.hostRole == null ? "COMPANY" : sc.hostRole);
        row.put("organizationName", orgName);
        row.put("companyName", orgName);
        row.put("owned", owned);
        row.put("title", sc.title);
        row.put("skillName", sc.skillName);
        row.put("category", sc.category);
        row.put("instructorName", sc.instructorName);
        row.put("scheduleDate", sc.scheduleDate);
        row.put("duration", sc.duration);
        row.put("mode", sc.mode);
        row.put("platform", sc.platform == null ? "Google Meet" : sc.platform);
        row.put("meetingLinkOrVenue", sc.meetingLinkOrVenue);
        row.put("materialUrl", sc.materialUrl);
        row.put("recordingUrl", sc.recordingUrl);
        row.put("classStatus", status);
        row.put("description", sc.description);
        row.put("maxSeats", sc.maxSeats);
        row.put("enrolledCount", enrolledCount);
        row.put("attendedCount", attendedCount);
        row.put("enrolled", myEnrollment != null);
        row.put("attended", myEnrollment != null && myEnrollment.attended);
        row.put("attendedAt", myEnrollment == null ? null : myEnrollment.attendedAt);
        row.put("enrollmentStatus", myEnrollment == null ? null : myEnrollment.status);
        row.put("createdAt", sc.createdAt);
        return row;
    }
}
