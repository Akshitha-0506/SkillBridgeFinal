package com.portal.service;

import com.portal.dto.PortalDtos.*;
import com.portal.entity.*;
import com.portal.repository.*;
import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

@Service
public class DataManagementService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserRepository users;
    private final CollegeRepository colleges;
    private final StudentRepository students;
    private final CompanyRepository companies;
    private final FacultyRepository facultyRepo;
    private final DepartmentRepository departments;
    private final AcademicRecordRepository academicRecords;
    private final AttendanceRecordRepository attendanceRecords;
    private final StudentSkillRepository studentSkills;
    private final CompanyRequiredSkillRepository requiredSkills;
    private final ProjectRepository projects;
    private final CertificationRepository certifications;
    private final AchievementRepository achievements;
    private final MentoringRecordRepository mentoringRecords;
    private final LeaveRequestRepository leaveRequests;
    private final PlacementRepository placements;
    private final InternshipRepository internships;
    private final ApplicationRepository applications;
    private final InterviewRepository interviews;
    private final DataImportLogRepository importLogs;
    private final ErpIntegrationRepository erpIntegrations;
    private final PasswordEncoder passwordEncoder;
    private final PortalService portalService;
    private final RestClient.Builder restClientBuilder;

    public DataManagementService(UserRepository users, CollegeRepository colleges, StudentRepository students,
            CompanyRepository companies, FacultyRepository facultyRepo, DepartmentRepository departments,
            AcademicRecordRepository academicRecords, AttendanceRecordRepository attendanceRecords,
            StudentSkillRepository studentSkills, CompanyRequiredSkillRepository requiredSkills,
            ProjectRepository projects, CertificationRepository certifications, AchievementRepository achievements,
            MentoringRecordRepository mentoringRecords, LeaveRequestRepository leaveRequests,
            PlacementRepository placements, InternshipRepository internships, ApplicationRepository applications,
            InterviewRepository interviews, DataImportLogRepository importLogs,
            ErpIntegrationRepository erpIntegrations, PasswordEncoder passwordEncoder,
            PortalService portalService, RestClient.Builder restClientBuilder) {
        this.users = users;
        this.colleges = colleges;
        this.students = students;
        this.companies = companies;
        this.facultyRepo = facultyRepo;
        this.departments = departments;
        this.academicRecords = academicRecords;
        this.attendanceRecords = attendanceRecords;
        this.studentSkills = studentSkills;
        this.requiredSkills = requiredSkills;
        this.projects = projects;
        this.certifications = certifications;
        this.achievements = achievements;
        this.mentoringRecords = mentoringRecords;
        this.leaveRequests = leaveRequests;
        this.placements = placements;
        this.internships = internships;
        this.applications = applications;
        this.interviews = interviews;
        this.importLogs = importLogs;
        this.erpIntegrations = erpIntegrations;
        this.passwordEncoder = passwordEncoder;
        this.portalService = portalService;
        this.restClientBuilder = restClientBuilder;
    }

    // ---------- College Admin: Faculty & Mentors ----------
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listFaculty(Long userId) {
        College college = collegeFor(userId);
        return facultyRepo.findByCollege_IdOrderByNameAsc(college.id).stream().map(this::facultyView).toList();
    }

    @Transactional
    public Map<String, Object> addFaculty(Long userId, FacultyRequest request) {
        College college = collegeFor(userId);
        Faculty f = new Faculty();
        f.college = college;
        f.name = request.name().trim();
        f.email = request.email().trim().toLowerCase(Locale.ROOT);
        f.department = request.department().trim();
        f.designation = (request.designation() == null || request.designation().isBlank())
                ? "Assistant Professor" : request.designation().trim();
        f.specialization = request.specialization() == null ? null : request.specialization().trim();
        f.mentor = request.mentor() == null || request.mentor();
        Faculty saved = facultyRepo.save(f);
        college.facultyCount = (int) facultyRepo.countByCollege_Id(college.id);
        colleges.save(college);
        return facultyView(saved);
    }

    // ---------- College Admin: Student Verification, Attendance, OD/Leave, Mentoring, Rankings ----------
    @Transactional
    public Map<String, Object> verifyStudent(Long userId, Long studentId, VerificationRequest request) {
        College college = collegeFor(userId);
        Student student = students.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        if (!student.collegeName.toLowerCase(Locale.ROOT).contains(college.collegeName.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Student does not belong to your college");
        }
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PENDING", "VERIFIED", "FLAGGED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be PENDING, VERIFIED, or FLAGGED");
        }
        student.verificationStatus = status;
        student.verificationNotes = request.notes() == null ? null : request.notes().trim();
        students.save(student);
        portalService.pushNotification(student.user, "Background verification updated to " + status + " by " + college.collegeName + ".");
        return map("id", student.id, "fullName", student.fullName, "verificationStatus", student.verificationStatus,
                "verificationNotes", student.verificationNotes);
    }

    @Transactional
    public Map<String, Object> recordAttendance(Long userId, AttendanceUpdateRequest request) {
        College college = collegeFor(userId);
        Student student = students.findById(request.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        if (!student.collegeName.toLowerCase(Locale.ROOT).contains(college.collegeName.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Student does not belong to your college");
        }
        AttendanceRecord rec = new AttendanceRecord();
        rec.student = student;
        rec.recordedOn = request.recordedOn() == null ? LocalDate.now() : request.recordedOn();
        rec.attendancePercentage = request.attendancePercentage().setScale(2, RoundingMode.HALF_UP);
        attendanceRecords.save(rec);

        student.attendancePercentage = rec.attendancePercentage;
        students.save(student);
        portalService.pushNotification(student.user, "Attendance updated to " + rec.attendancePercentage + "%.");
        return map("id", rec.id, "studentId", student.id, "studentName", student.fullName,
                "attendancePercentage", rec.attendancePercentage, "recordedOn", rec.recordedOn);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listMentoringRecords(Long userId) {
        User user = user(userId);
        List<MentoringRecord> list = switch (user.role) {
            case "COLLEGE" -> mentoringRecords.findByStudent_CollegeNameContainingIgnoreCaseOrderBySessionDateDesc(collegeFor(userId).collegeName);
            case "STUDENT" -> mentoringRecords.findByStudent_IdOrderBySessionDateDesc(studentFor(userId).id);
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Mentoring records are for colleges and students");
        };
        return list.stream().map(m -> map("id", m.id, "studentId", m.student.id, "studentName", m.student.fullName,
                "mentorName", m.mentorName, "notes", m.notes, "sessionDate", m.sessionDate)).toList();
    }

    @Transactional
    public Map<String, Object> addMentoringRecord(Long userId, MentoringRequest request) {
        College college = collegeFor(userId);
        Student student = students.findById(request.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        if (!student.collegeName.toLowerCase(Locale.ROOT).contains(college.collegeName.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Student does not belong to your college");
        }
        MentoringRecord rec = new MentoringRecord();
        rec.student = student;
        rec.mentorName = request.mentorName().trim();
        rec.notes = request.notes().trim();
        rec.sessionDate = request.sessionDate() == null ? LocalDate.now() : request.sessionDate();
        MentoringRecord saved = mentoringRecords.save(rec);
        portalService.pushNotification(student.user, "New mentoring session logged by " + saved.mentorName + ".");
        return map("id", saved.id, "studentId", student.id, "studentName", student.fullName,
                "mentorName", saved.mentorName, "notes", saved.notes, "sessionDate", saved.sessionDate);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listLeaveRequests(Long userId) {
        User user = user(userId);
        List<LeaveRequest> list = switch (user.role) {
            case "COLLEGE" -> leaveRequests.findByStudent_CollegeNameContainingIgnoreCaseOrderByCreatedAtDesc(collegeFor(userId).collegeName);
            case "STUDENT" -> leaveRequests.findByStudent_IdOrderByCreatedAtDesc(studentFor(userId).id);
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN, "OD & Leave records are for students and colleges");
        };
        return list.stream().map(this::leaveView).toList();
    }

    @Transactional
    public Map<String, Object> submitLeaveRequest(Long userId, LeaveSubmitRequest request) {
        Student student = studentFor(userId);
        String type = request.requestType().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("OD", "LEAVE").contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request type must be OD or LEAVE");
        }
        if (request.toDate().isBefore(request.fromDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date cannot precede start date");
        }
        LeaveRequest lr = new LeaveRequest();
        lr.student = student;
        lr.requestType = type;
        lr.fromDate = request.fromDate();
        lr.toDate = request.toDate();
        lr.reason = request.reason().trim();
        LeaveRequest saved = leaveRequests.save(lr);
        return leaveView(saved);
    }

    @Transactional
    public Map<String, Object> decideLeaveRequest(Long userId, Long leaveId, LeaveDecisionRequest request) {
        College college = collegeFor(userId);
        LeaveRequest lr = leaveRequests.findById(leaveId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leave request not found"));
        if (!lr.student.collegeName.toLowerCase(Locale.ROOT).contains(college.collegeName.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Request does not belong to your college");
        }
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("APPROVED", "REJECTED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision must be APPROVED or REJECTED");
        }
        lr.status = status;
        lr.reviewerNote = request.reviewerNote() == null ? null : request.reviewerNote().trim();
        LeaveRequest saved = leaveRequests.save(lr);
        portalService.pushNotification(lr.student.user, lr.requestType + " request (" + lr.fromDate + ") was " + status.toLowerCase(Locale.ROOT) + ".");
        return leaveView(saved);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> collegeRankings() {
        List<College> all = colleges.findAll();
        List<Map<String, Object>> ranked = new ArrayList<>();
        for (College c : all) {
            List<Student> colStudents = students.findByCollegeNameContainingIgnoreCase(c.collegeName);
            long placed = colStudents.stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
            double placementPct = colStudents.isEmpty() ? 0 : Math.round(placed * 1000.0 / colStudents.size()) / 10.0;
            double avgCgpa = colStudents.stream().map(s -> s.cgpa).filter(Objects::nonNull)
                    .mapToDouble(BigDecimal::doubleValue).average().orElse(0);
            double score = Math.round((placementPct * 0.6 + avgCgpa * 4.0) * 10.0) / 10.0;
            ranked.add(map("collegeId", c.id, "collegeName", c.collegeName, "address", c.address,
                    "students", colStudents.size(), "placed", placed, "placementPercentage", placementPct,
                    "averageCgpa", Math.round(avgCgpa * 100.0) / 100.0, "score", score));
        }
        ranked.sort(Comparator.comparingDouble((Map<String, Object> m) -> (Double) m.get("score")).reversed());
        for (int i = 0; i < ranked.size(); i++) ranked.get(i).put("rank", i + 1);
        return ranked;
    }

    // ---------- Student 360 Portfolio & Auto Academic Sync ----------
    @Transactional(readOnly = true)
    public Map<String, Object> studentPortfolio(Long userId) {
        Student student = studentFor(userId);
        List<AcademicRecord> academics = academicRecords.findByStudent_IdOrderBySemesterAsc(student.id);
        List<AttendanceRecord> attendanceList = attendanceRecords.findByStudent_IdOrderByRecordedOnDesc(student.id);
        List<Project> projectList = projects.findByStudent_IdOrderByCompletedOnDesc(student.id);
        List<Certification> certList = certifications.findByStudent_IdOrderByIssuedOnDesc(student.id);
        List<Achievement> achievementList = achievements.findByStudent_IdOrderByAchievedOnDesc(student.id);
        List<MentoringRecord> mentoringList = mentoringRecords.findByStudent_IdOrderBySessionDateDesc(student.id);
        List<LeaveRequest> leaves = leaveRequests.findByStudent_IdOrderByCreatedAtDesc(student.id);
        List<Interview> studentInterviews = interviews.findByStudent_IdOrderByScheduledAtAsc(student.id);
        List<Application> studentApps = applications.findByStudent_IdOrderByAppliedAtDesc(student.id);

        long completedCourses = achievementList.stream().filter(a -> "COURSE".equalsIgnoreCase(a.category)).count();
        long internshipApps = studentApps.stream().filter(a -> "INTERNSHIP".equalsIgnoreCase(a.opportunityType)).count();

        return map(
                "summary", map(
                        "totalSkills", studentSkills.findByStudent_Id(student.id).size(),
                        "totalCertifications", certList.size(),
                        "totalProjects", projectList.size(),
                        "completedCourses", completedCourses,
                        "internshipRecords", internshipApps,
                        "verificationStatus", student.verificationStatus == null ? "PENDING" : student.verificationStatus
                ),
                "academics", academics.stream().map(a -> map("id", a.id, "semester", a.semester, "cgpa", a.cgpa,
                        "attendancePercentage", a.attendancePercentage, "backlogs", a.backlogs)).toList(),
                "attendanceHistory", attendanceList.stream().limit(12).map(a -> map("id", a.id,
                        "recordedOn", a.recordedOn, "attendancePercentage", a.attendancePercentage)).toList(),
                "projects", projectList.stream().map(p -> map("id", p.id, "title", p.title, "summary", p.summary,
                        "technologies", p.technologies, "completedOn", p.completedOn)).toList(),
                "certifications", certList.stream().map(c -> map("id", c.id, "title", c.title, "issuer", c.issuer,
                        "issuedOn", c.issuedOn)).toList(),
                "achievements", achievementList.stream().map(a -> map("id", a.id, "title", a.title, "category", a.category,
                        "organization", a.organization, "scoreOrRank", a.scoreOrRank, "achievedOn", a.achievedOn, "notes", a.notes)).toList(),
                "mentoring", mentoringList.stream().map(m -> map("id", m.id, "mentorName", m.mentorName,
                        "notes", m.notes, "sessionDate", m.sessionDate)).toList(),
                "leaves", leaves.stream().map(this::leaveView).toList(),
                "interviews", studentInterviews.stream().map(this::interviewView).toList()
        );
    }

    @Transactional
    public Map<String, Object> upsertAcademicRecord(Long userId, AcademicRecordRequest request) {
        Student student = studentFor(userId);
        AcademicRecord rec = academicRecords.findByStudent_IdAndSemester(student.id, request.semester())
                .orElseGet(AcademicRecord::new);
        rec.student = student;
        rec.semester = request.semester();
        rec.cgpa = request.cgpa().setScale(2, RoundingMode.HALF_UP);
        rec.attendancePercentage = request.attendancePercentage().setScale(2, RoundingMode.HALF_UP);
        rec.backlogs = request.backlogs();
        academicRecords.save(rec);

        // Automatically recalculate cumulative CGPA, attendance, semester, and active backlogs
        List<AcademicRecord> all = academicRecords.findByStudent_IdOrderBySemesterAsc(student.id);
        double avgCgpa = all.stream().mapToDouble(a -> a.cgpa.doubleValue()).average().orElse(rec.cgpa.doubleValue());
        double avgAtt = all.stream().mapToDouble(a -> a.attendancePercentage.doubleValue()).average().orElse(rec.attendancePercentage.doubleValue());
        int maxSem = all.stream().mapToInt(a -> a.semester).max().orElse(rec.semester);
        int latestBacklogs = all.get(all.size() - 1).backlogs;
        student.cgpa = BigDecimal.valueOf(avgCgpa).setScale(2, RoundingMode.HALF_UP);
        student.attendancePercentage = BigDecimal.valueOf(avgAtt).setScale(2, RoundingMode.HALF_UP);
        student.semester = maxSem;
        student.activeBacklogs = latestBacklogs;
        students.save(student);

        return map("id", rec.id, "semester", rec.semester, "cgpa", rec.cgpa,
                "overallCgpa", student.cgpa, "attendancePercentage", student.attendancePercentage, "activeBacklogs", student.activeBacklogs);
    }

    @Transactional
    public Map<String, Object> addProject(Long userId, ProjectRequest request) {
        Student student = studentFor(userId);
        Project p = new Project();
        p.student = student;
        p.title = request.title().trim();
        p.summary = request.summary().trim();
        p.technologies = request.technologies() == null ? null : request.technologies().trim();
        p.completedOn = request.completedOn() == null ? LocalDate.now() : request.completedOn();
        Project saved = projects.save(p);
        return map("id", saved.id, "title", saved.title, "summary", saved.summary,
                "technologies", saved.technologies, "completedOn", saved.completedOn);
    }

    @Transactional
    public Map<String, Object> addCertification(Long userId, CertificationRequest request) {
        Student student = studentFor(userId);
        Certification c = new Certification();
        c.student = student;
        c.title = request.title().trim();
        c.issuer = request.issuer().trim();
        c.issuedOn = request.issuedOn() == null ? LocalDate.now() : request.issuedOn();
        Certification saved = certifications.save(c);
        portalService.pushNotification(student.user, "New certification added: " + saved.title + " (" + saved.issuer + ").");
        return map("id", saved.id, "title", saved.title, "issuer", saved.issuer, "issuedOn", saved.issuedOn);
    }

    @Transactional
    public Map<String, Object> addAchievement(Long userId, AchievementRequest request) {
        Student student = studentFor(userId);
        String cat = request.category().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("HACKATHON", "AWARD", "COMPETITIVE_EXAM", "HIGHER_EDUCATION", "COURSE").contains(cat)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Category must be HACKATHON, AWARD, COMPETITIVE_EXAM, HIGHER_EDUCATION, or COURSE");
        }
        Achievement a = new Achievement();
        a.student = student;
        a.title = request.title().trim();
        a.category = cat;
        a.organization = request.organization();
        a.scoreOrRank = request.scoreOrRank();
        a.achievedOn = request.achievedOn() == null ? LocalDate.now() : request.achievedOn();
        a.notes = request.notes();
        Achievement saved = achievements.save(a);
        return map("id", saved.id, "title", saved.title, "category", saved.category,
                "organization", saved.organization, "scoreOrRank", saved.scoreOrRank, "achievedOn", saved.achievedOn);
    }

    // ---------- Company Portal: Auto-Eligibility & Interview Scheduling ----------
    @Transactional(readOnly = true)
    public Map<String, Object> eligibleStudentsForOpportunity(Long companyUserId, String opportunityType, Long opportunityId) {
        Company company = companyFor(companyUserId);
        String type = opportunityType.trim().toUpperCase(Locale.ROOT);
        BigDecimal minCgpa;
        Integer maxBacklogs;
        String eligibleBranches;
        Integer gradYear;
        Set<String> reqSkillSet;
        String title;

        if ("PLACEMENT".equals(type)) {
            Placement p = placements.findById(opportunityId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Placement not found"));
            if (!p.company.id.equals(company.id)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your placement");
            minCgpa = p.minCgpa;
            maxBacklogs = p.maxBacklogs;
            eligibleBranches = p.eligibleBranches;
            gradYear = p.graduationYear;
            reqSkillSet = splitNorm(p.requiredSkills);
            title = p.title;
        } else if ("INTERNSHIP".equals(type)) {
            Internship i = internships.findById(opportunityId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Internship not found"));
            if (!i.company.id.equals(company.id)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your internship");
            minCgpa = i.minCgpa;
            maxBacklogs = null;
            eligibleBranches = "";
            gradYear = null;
            reqSkillSet = splitNorm(i.requiredSkills);
            title = i.title;
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type must be PLACEMENT or INTERNSHIP");
        }

        List<Map<String, Object>> matched = findEligibleStudents(minCgpa, maxBacklogs, eligibleBranches, gradYear, reqSkillSet);
        return map("opportunityType", type, "opportunityId", opportunityId, "title", title,
                "eligibleCount", matched.size(), "students", matched);
    }

    public int notifyEligibleForPlacement(Placement p) {
        List<Map<String, Object>> eligible = findEligibleStudents(
                p.minCgpa, p.maxBacklogs, p.eligibleBranches, p.graduationYear, splitNorm(p.requiredSkills));
        int sent = 0;
        for (Map<String, Object> row : eligible) {
            Long studentId = (Long) row.get("id");
            students.findById(studentId).ifPresent(s ->
                    portalService.pushNotification(s.user, "Eligible job match: " + p.title + " at " + p.company.companyName + " (" + p.salaryPackage + ")."));
            sent++;
        }
        return sent;
    }

    public int notifyEligibleForInternship(Internship i) {
        List<Map<String, Object>> eligible = findEligibleStudents(
                i.minCgpa, null, "", null, splitNorm(i.requiredSkills));
        int sent = 0;
        for (Map<String, Object> row : eligible) {
            Long studentId = (Long) row.get("id");
            students.findById(studentId).ifPresent(s ->
                    portalService.pushNotification(s.user, "Eligible internship: " + i.title + " at " + i.company.companyName + " (" + i.duration + ")."));
            sent++;
        }
        return sent;
    }

    @Transactional
    public Map<String, Object> scheduleInterview(Long companyUserId, InterviewRequest request) {
        Company company = companyFor(companyUserId);
        Application app = applications.findById(request.applicationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        boolean owns = "INTERNSHIP".equals(app.opportunityType)
                ? internships.findById(app.opportunityId).map(i -> i.company.id.equals(company.id)).orElse(false)
                : placements.findById(app.opportunityId).map(p -> p.company.id.equals(company.id)).orElse(false);
        if (!owns) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot schedule an interview for this application");

        String mode = request.mode().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ONLINE", "ONSITE").contains(mode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mode must be ONLINE or ONSITE");
        }
        Interview interview = new Interview();
        interview.application = app;
        interview.company = company;
        interview.student = app.student;
        interview.roundName = request.roundName().trim();
        interview.scheduledAt = request.scheduledAt();
        interview.mode = mode;
        interview.locationOrLink = request.locationOrLink();
        Interview saved = interviews.save(interview);

        app.status = "INTERVIEW";
        applications.save(app);
        portalService.pushNotification(app.student.user, "Interview scheduled: " + saved.roundName + " with " + company.companyName + " on " + saved.scheduledAt.toLocalDate() + ".");
        return interviewView(saved);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listInterviews(Long userId) {
        User user = user(userId);
        List<Interview> list = switch (user.role) {
            case "COMPANY" -> interviews.findByCompany_IdOrderByScheduledAtAsc(companyFor(userId).id);
            case "STUDENT" -> interviews.findByStudent_IdOrderByScheduledAtAsc(studentFor(userId).id);
            case "COLLEGE" -> {
                String col = collegeFor(userId).collegeName.toLowerCase(Locale.ROOT);
                yield interviews.findAll().stream()
                        .filter(i -> i.student.collegeName.toLowerCase(Locale.ROOT).contains(col)).toList();
            }
            default -> List.of();
        };
        return list.stream().map(this::interviewView).toList();
    }

    @Transactional
    public Map<String, Object> updateInterview(Long companyUserId, Long interviewId, InterviewUpdateRequest request) {
        Company company = companyFor(companyUserId);
        Interview interview = interviews.findById(interviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Interview not found"));
        if (!interview.company.id.equals(company.id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your interview");
        }
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("SCHEDULED", "COMPLETED", "CANCELLED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be SCHEDULED, COMPLETED, or CANCELLED");
        }
        interview.status = status;
        interview.feedback = request.feedback();
        Interview saved = interviews.save(interview);
        portalService.pushNotification(interview.student.user, "Interview update (" + saved.roundName + "): " + status.toLowerCase(Locale.ROOT) + ".");
        return interviewView(saved);
    }

    // ---------- Automatic Data Management: Bulk CSV & Excel (.xlsx) Import ----------
    @Transactional
    public Map<String, Object> importStudents(Long userId, BulkImportRequest request) {
        User uploader = user(userId);
        College college = collegeFor(userId);
        List<String[]> rows = parseImportRows(request);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No data rows found in uploaded CSV/Excel file.");
        }

        // Detect header row
        int startIndex = 0;
        String firstCell = rows.get(0)[0].trim().toLowerCase(Locale.ROOT);
        if (firstCell.contains("name") || firstCell.contains("full") || firstCell.contains("student")) {
            startIndex = 1;
        }

        int totalRows = Math.max(0, rows.size() - startIndex);
        int imported = 0;
        int duplicates = 0;
        int errors = 0;
        List<String> errorDetails = new ArrayList<>();
        String defaultPass = (request.defaultPassword() == null || request.defaultPassword().length() < 8)
                ? "Student@2026" : request.defaultPassword();
        String encodedPassword = passwordEncoder.encode(defaultPass);

        Set<String> seenEmails = new HashSet<>();
        Set<String> seenRolls = new HashSet<>();

        for (int i = startIndex; i < rows.size(); i++) {
            int rowNum = i + 1;
            String[] cols = rows.get(i);
            if (cols.length < 5 || Arrays.stream(cols).allMatch(String::isBlank)) continue;

            String fullName = cell(cols, 0);
            String email = cell(cols, 1).toLowerCase(Locale.ROOT);
            String rollNumber = cell(cols, 2);
            String branch = cell(cols, 3);
            String yearStr = cell(cols, 4);
            String phone = cell(cols, 5).isBlank() ? "9000000000" : cell(cols, 5);
            String cgpaStr = cell(cols, 6);
            String attStr = cell(cols, 7);
            String backlogsStr = cell(cols, 8);
            String batchStr = cell(cols, 9);

            if (fullName.isBlank() || !EMAIL_PATTERN.matcher(email).matches() || rollNumber.isBlank() || branch.isBlank()) {
                errors++;
                errorDetails.add("Row " + rowNum + ": Missing/invalid name, email, rollNumber, or branch.");
                continue;
            }
            if (seenEmails.contains(email) || seenRolls.contains(rollNumber.toLowerCase(Locale.ROOT))
                    || users.existsByEmailIgnoreCase(email) || students.existsByRollNumberIgnoreCase(rollNumber)) {
                duplicates++;
                errorDetails.add("Row " + rowNum + ": Duplicate email (" + email + ") or roll number (" + rollNumber + ").");
                continue;
            }

            try {
                int year = yearStr.isBlank() ? 3 : Integer.parseInt(yearStr.replaceAll("[^0-9]", ""));
                if (year < 1 || year > 8) throw new IllegalArgumentException("Year must be 1-8");
                BigDecimal cgpa = cgpaStr.isBlank() ? new BigDecimal("7.50") : new BigDecimal(cgpaStr);
                if (cgpa.compareTo(BigDecimal.ZERO) < 0 || cgpa.compareTo(new BigDecimal("10.00")) > 0)
                    throw new IllegalArgumentException("CGPA must be 0-10");
                BigDecimal attendance = attStr.isBlank() ? new BigDecimal("85.00") : new BigDecimal(attStr);
                if (attendance.compareTo(BigDecimal.ZERO) < 0 || attendance.compareTo(new BigDecimal("100.00")) > 0)
                    throw new IllegalArgumentException("Attendance must be 0-100");
                int backlogs = backlogsStr.isBlank() ? 0 : Integer.parseInt(backlogsStr);
                int batch = batchStr.isBlank() ? LocalDate.now().getYear() + (4 - Math.min(4, year)) : Integer.parseInt(batchStr);

                User u = new User();
                u.email = email;
                u.passwordHash = encodedPassword;
                u.role = "STUDENT";
                users.save(u);

                Student s = new Student();
                s.user = u;
                s.fullName = fullName;
                s.rollNumber = rollNumber;
                s.collegeName = college.collegeName;
                s.branch = branch;
                s.department = branch;
                s.course = "B.Tech";
                s.yearOfStudy = year;
                s.semester = Math.min(8, year * 2);
                s.batch = batch;
                s.phoneNumber = phone.length() >= 10 ? phone : "9000000000";
                s.cgpa = cgpa.setScale(2, RoundingMode.HALF_UP);
                s.attendancePercentage = attendance.setScale(2, RoundingMode.HALF_UP);
                s.activeBacklogs = Math.max(0, backlogs);
                s.placementStatus = "AVAILABLE";
                s.verificationStatus = "VERIFIED";
                students.save(s);

                AcademicRecord ar = new AcademicRecord();
                ar.student = s;
                ar.semester = s.semester;
                ar.cgpa = s.cgpa;
                ar.attendancePercentage = s.attendancePercentage;
                ar.backlogs = s.activeBacklogs;
                academicRecords.save(ar);

                seenEmails.add(email);
                seenRolls.add(rollNumber.toLowerCase(Locale.ROOT));
                imported++;
            } catch (Exception ex) {
                errors++;
                errorDetails.add("Row " + rowNum + ": " + ex.getMessage());
            }
        }

        DataImportLog log = new DataImportLog();
        log.uploadedBy = uploader;
        log.collegeName = college.collegeName;
        log.fileName = request.fileName().trim();
        log.fileType = request.fileName().toLowerCase(Locale.ROOT).endsWith(".xlsx") ? "EXCEL" : "CSV";
        log.totalRows = totalRows;
        log.importedCount = imported;
        log.duplicateCount = duplicates;
        log.errorCount = errors;
        String summary = errorDetails.isEmpty()
                ? "Imported " + imported + " of " + totalRows + " students cleanly."
                : String.join(" ; ", errorDetails.stream().limit(15).toList());
        log.reportSummary = summary.length() > 2900 ? summary.substring(0, 2900) : summary;
        DataImportLog savedLog = importLogs.save(log);

        portalService.pushNotification(uploader, "Bulk import (" + log.fileName + "): " + imported + " imported, " + duplicates + " duplicates, " + errors + " errors.");
        return map("log", importLogView(savedLog), "errors", errorDetails);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listImportLogs(Long userId) {
        collegeFor(userId);
        return importLogs.findTop20ByOrderByImportedAtDesc().stream().map(this::importLogView).toList();
    }

    // ---------- External College ERP Integration ----------
    @Transactional
    public Map<String, Object> configureAndSyncErp(Long userId, ErpConfigRequest request) {
        College college = collegeFor(userId);
        String url = request.apiEndpoint().trim();
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ERP API endpoint must start with https:// or http://");
        }
        String schedule = (request.schedule() == null || request.schedule().isBlank())
                ? "MANUAL" : request.schedule().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("MANUAL", "HOURLY", "DAILY").contains(schedule)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Schedule must be MANUAL, HOURLY, or DAILY");
        }

        ErpIntegration cfg = erpIntegrations.findByCollege_Id(college.id).stream().findFirst()
                .orElseGet(ErpIntegration::new);
        cfg.college = college;
        cfg.providerName = request.providerName().trim();
        cfg.apiEndpoint = url;
        cfg.schedule = schedule;
        cfg.active = true;
        cfg.lastSyncAt = Instant.now();

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = restClientBuilder.build().get().uri(url).retrieve().body(Map.class);
            cfg.lastStatus = "SYNCED";
            cfg.lastMessage = payload == null ? "Connected to ERP endpoint (empty payload)." : "Connected and fetched live ERP payload.";
        } catch (Exception ex) {
            cfg.lastStatus = "UNREACHABLE";
            cfg.lastMessage = "Could not connect to authorized ERP endpoint (" + ex.getClass().getSimpleName() + "). No synthetic data was generated.";
        }
        ErpIntegration saved = erpIntegrations.save(cfg);
        return erpView(saved);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listErpIntegrations(Long userId) {
        College college = collegeFor(userId);
        return erpIntegrations.findByCollege_Id(college.id).stream().map(this::erpView).toList();
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void scheduledErpSync() {
        for (ErpIntegration cfg : erpIntegrations.findByActiveTrue()) {
            if ("MANUAL".equalsIgnoreCase(cfg.schedule)) continue;
            cfg.lastSyncAt = Instant.now();
            try {
                restClientBuilder.build().get().uri(cfg.apiEndpoint).retrieve().toBodilessEntity();
                cfg.lastStatus = "SYNCED";
                cfg.lastMessage = "Scheduled sync succeeded.";
            } catch (Exception ex) {
                cfg.lastStatus = "UNREACHABLE";
                cfg.lastMessage = "Scheduled sync failed: ERP endpoint unreachable.";
            }
            erpIntegrations.save(cfg);
        }
    }

    // ---------- Demo Data Removal ----------
    @Transactional
    public Map<String, Object> removeDemoData(Long userId) {
        User actor = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
        if (!"ADMIN".equals(actor.role)) {
            collegeFor(userId);
        }
        int removedStudents = 0, removedCompanies = 0, removedColleges = 0;

        List<Application> demoApps = applications.findAll().stream().filter(a -> a.demoData).toList();
        applications.deleteAll(demoApps);
        List<AcademicRecord> demoAcad = academicRecords.findAll().stream().filter(a -> a.demoData).toList();
        academicRecords.deleteAll(demoAcad);
        List<AttendanceRecord> demoAtt = attendanceRecords.findAll().stream().filter(a -> a.demoData).toList();
        attendanceRecords.deleteAll(demoAtt);
        List<Project> demoProj = projects.findAll().stream().filter(p -> p.demoData).toList();
        projects.deleteAll(demoProj);
        List<Certification> demoCert = certifications.findAll().stream().filter(c -> c.demoData).toList();
        certifications.deleteAll(demoCert);
        List<MentoringRecord> demoMent = mentoringRecords.findAll().stream().filter(m -> m.demoData).toList();
        mentoringRecords.deleteAll(demoMent);
        List<Achievement> demoAch = achievements.findAll().stream().filter(a -> a.demoData).toList();
        achievements.deleteAll(demoAch);

        List<Student> demoStudents = students.findAll().stream().filter(s -> s.demoData).toList();
        for (Student s : demoStudents) {
            studentSkills.deleteAll(studentSkills.findByStudent_Id(s.id));
            interviews.deleteAll(interviews.findByStudent_IdOrderByScheduledAtAsc(s.id));
            leaveRequests.deleteAll(leaveRequests.findByStudent_IdOrderByCreatedAtDesc(s.id));
            students.delete(s);
            removedStudents++;
        }

        List<Internship> demoInt = internships.findAll().stream().filter(i -> i.demoData).toList();
        internships.deleteAll(demoInt);
        List<Placement> demoPlac = placements.findAll().stream().filter(p -> p.demoData).toList();
        placements.deleteAll(demoPlac);

        List<Company> demoCompanies = companies.findAll().stream().filter(c -> c.demoData).toList();
        for (Company c : demoCompanies) {
            requiredSkills.deleteAll(requiredSkills.findByCompany_Id(c.id));
            companies.delete(c);
            removedCompanies++;
        }

        List<College> demoColleges = colleges.findAll().stream()
                .filter(c -> c.demoData && !c.user.id.equals(userId)).toList();
        for (College c : demoColleges) {
            departments.deleteAll(departments.findByCollege_Id(c.id));
            facultyRepo.deleteAll(facultyRepo.findByCollege_IdOrderByNameAsc(c.id));
            colleges.delete(c);
            removedColleges++;
        }

        List<User> demoUsers = users.findAll().stream()
                .filter(u -> u.demoData && !u.id.equals(userId)).toList();
        users.deleteAll(demoUsers);

        return map("removedStudents", removedStudents, "removedCompanies", removedCompanies,
                "removedColleges", removedColleges, "message", "Demo sample records removed from MySQL.");
    }

    // ---------- Helpers ----------
    private List<Map<String, Object>> findEligibleStudents(BigDecimal minCgpa, Integer maxBacklogs,
            String eligibleBranches, Integer gradYear, Set<String> reqSkillSet) {
        List<String> branchFilters = eligibleBranches == null || eligibleBranches.isBlank()
                ? List.of()
                : Arrays.stream(eligibleBranches.split(",")).map(s -> s.trim().toLowerCase(Locale.ROOT))
                        .filter(s -> !s.isBlank()).toList();
        List<Map<String, Object>> eligible = new ArrayList<>();

        for (Student s : students.findAll()) {
            if (minCgpa != null && (s.cgpa == null || s.cgpa.compareTo(minCgpa) < 0)) continue;
            if (maxBacklogs != null && (s.activeBacklogs != null && s.activeBacklogs > maxBacklogs)) continue;
            if (gradYear != null && (s.batch == null || !s.batch.equals(gradYear))) continue;
            if (!branchFilters.isEmpty()) {
                String b = (s.branch == null ? "" : s.branch).toLowerCase(Locale.ROOT);
                boolean branchOk = branchFilters.stream().anyMatch(f -> b.contains(f) || f.contains(b)
                        || (f.equals("it") && b.contains("information technology"))
                        || (f.equals("cs") && b.contains("computer science")));
                if (!branchOk) continue;
            }
            Set<String> owned = studentSkills.findByStudent_Id(s.id).stream()
                    .map(ss -> ss.skill.name.trim().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
            long matched = reqSkillSet.stream().filter(owned::contains).count();
            int matchPct = reqSkillSet.isEmpty() ? 100 : (int) Math.round(matched * 100.0 / reqSkillSet.size());
            int certCount = certifications.findByStudent_IdOrderByIssuedOnDesc(s.id).size();

            eligible.add(map("id", s.id, "fullName", s.fullName, "email", s.user.email,
                    "collegeName", s.collegeName, "branch", s.branch, "cgpa", s.cgpa,
                    "activeBacklogs", s.activeBacklogs == null ? 0 : s.activeBacklogs,
                    "batch", s.batch, "certifications", certCount,
                    "skills", studentSkills.findByStudent_Id(s.id).stream().map(ss -> ss.skill.name).toList(),
                    "skillMatchPercentage", matchPct));
        }
        eligible.sort(Comparator.comparingInt((Map<String, Object> m) -> (Integer) m.get("skillMatchPercentage")).reversed());
        return eligible;
    }

    private List<String[]> parseImportRows(BulkImportRequest request) {
        if (request.csvText() != null && !request.csvText().isBlank()) {
            return parseCsv(request.csvText());
        }
        if (request.fileBase64() == null || request.fileBase64().isBlank()) return List.of();
        String base64 = request.fileBase64();
        int comma = base64.indexOf(',');
        if (comma >= 0) base64 = base64.substring(comma + 1);
        byte[] bytes = Base64.getDecoder().decode(base64);
        if (request.fileName().toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            return parseXlsx(bytes);
        }
        return parseCsv(new String(bytes, StandardCharsets.UTF_8));
    }

    private static List<String[]> parseCsv(String text) {
        List<String[]> rows = new ArrayList<>();
        try (Scanner scanner = new Scanner(new StringReader(text))) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (line.isEmpty()) continue;
                rows.add(splitCsvLine(line));
            }
        }
        return rows;
    }

    private static String[] splitCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') inQuotes = !inQuotes;
            else if (ch == ',' && !inQuotes) { cells.add(cur.toString().trim()); cur.setLength(0); }
            else cur.append(ch);
        }
        cells.add(cur.toString().trim());
        return cells.toArray(new String[0]);
    }

    private static List<String[]> parseXlsx(byte[] bytes) {
        try {
            List<String> sharedStrings = new ArrayList<>();
            byte[] sheetBytes = null;
            try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    if ("xl/sharedStrings.xml".equals(entry.getName())) {
                        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                                .parse(new ByteArrayInputStream(zis.readAllBytes()));
                        NodeList sis = doc.getElementsByTagName("si");
                        for (int i = 0; i < sis.getLength(); i++) sharedStrings.add(sis.item(i).getTextContent());
                    } else if ("xl/worksheets/sheet1.xml".equals(entry.getName())) {
                        sheetBytes = zis.readAllBytes();
                    }
                }
            }
            if (sheetBytes == null) return List.of();
            Document sheet = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(new ByteArrayInputStream(sheetBytes));
            NodeList rowNodes = sheet.getElementsByTagName("row");
            List<String[]> rows = new ArrayList<>();
            for (int r = 0; r < rowNodes.getLength(); r++) {
                Element rowEl = (Element) rowNodes.item(r);
                NodeList cellNodes = rowEl.getElementsByTagName("c");
                List<String> cells = new ArrayList<>();
                for (int c = 0; c < cellNodes.getLength(); c++) {
                    Element cellEl = (Element) cellNodes.item(c);
                    String type = cellEl.getAttribute("t");
                    String ref = cellEl.getAttribute("r");
                    int colIdx = columnIndex(ref, cells.size());
                    while (cells.size() < colIdx) cells.add("");
                    NodeList vs = cellEl.getElementsByTagName("v");
                    String val = vs.getLength() > 0 ? vs.item(0).getTextContent() : cellEl.getTextContent();
                    if ("s".equals(type) && !val.isBlank()) {
                        int idx = Integer.parseInt(val.trim());
                        val = idx < sharedStrings.size() ? sharedStrings.get(idx) : val;
                    }
                    cells.add(val == null ? "" : val.trim());
                }
                rows.add(cells.toArray(new String[0]));
            }
            return rows;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not parse Excel (.xlsx) file: " + ex.getMessage());
        }
    }

    private static int columnIndex(String ref, int fallback) {
        if (ref == null || ref.isBlank()) return fallback;
        int col = 0;
        for (int i = 0; i < ref.length(); i++) {
            char ch = ref.charAt(i);
            if (Character.isLetter(ch)) col = col * 26 + (Character.toUpperCase(ch) - 'A' + 1);
            else break;
        }
        return col > 0 ? col - 1 : fallback;
    }

    private static String cell(String[] cols, int idx) {
        return idx < cols.length && cols[idx] != null ? cols[idx].trim() : "";
    }

    private static Set<String> splitNorm(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(",")).map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isBlank()).collect(Collectors.toSet());
    }

    private Map<String, Object> facultyView(Faculty f) {
        return map("id", f.id, "name", f.name, "email", f.email, "department", f.department,
                "designation", f.designation, "specialization", f.specialization, "mentor", f.mentor);
    }

    private Map<String, Object> leaveView(LeaveRequest lr) {
        return map("id", lr.id, "studentId", lr.student.id, "studentName", lr.student.fullName,
                "branch", lr.student.branch, "requestType", lr.requestType, "fromDate", lr.fromDate,
                "toDate", lr.toDate, "reason", lr.reason, "status", lr.status,
                "reviewerNote", lr.reviewerNote, "createdAt", lr.createdAt);
    }

    private Map<String, Object> interviewView(Interview i) {
        return map("id", i.id, "applicationId", i.application.id, "studentId", i.student.id,
                "studentName", i.student.fullName, "companyName", i.company.companyName,
                "roundName", i.roundName, "scheduledAt", i.scheduledAt, "mode", i.mode,
                "locationOrLink", i.locationOrLink, "status", i.status, "feedback", i.feedback);
    }

    private Map<String, Object> importLogView(DataImportLog l) {
        return map("id", l.id, "collegeName", l.collegeName, "fileName", l.fileName, "fileType", l.fileType,
                "totalRows", l.totalRows, "importedCount", l.importedCount, "duplicateCount", l.duplicateCount,
                "errorCount", l.errorCount, "reportSummary", l.reportSummary, "importedAt", l.importedAt);
    }

    private Map<String, Object> erpView(ErpIntegration e) {
        return map("id", e.id, "providerName", e.providerName, "apiEndpoint", e.apiEndpoint,
                "schedule", e.schedule, "active", e.active, "lastSyncAt", e.lastSyncAt,
                "lastStatus", e.lastStatus, "lastMessage", e.lastMessage);
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

    private College collegeFor(Long id) {
        return colleges.findByUser_Id(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "College profile not found"));
    }

    private Student studentFor(Long id) {
        return students.findByUser_Id(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found"));
    }

    private Company companyFor(Long id) {
        return companies.findByUser_Id(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company profile not found"));
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }
}
