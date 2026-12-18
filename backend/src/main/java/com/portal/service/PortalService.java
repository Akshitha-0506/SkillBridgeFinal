package com.portal.service;

import com.portal.dto.PortalDtos.*;
import com.portal.entity.*;
import com.portal.repository.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PortalService {
    private final UserRepository users;
    private final CollegeRepository colleges;
    private final StudentRepository students;
    private final CompanyRepository companies;
    private final DepartmentRepository departments;
    private final SkillRepository skills;
    private final StudentSkillRepository studentSkills;
    private final CompanyRequiredSkillRepository requiredSkills;
    private final InternshipRepository internships;
    private final PlacementRepository placements;
    private final ApplicationRepository applications;
    private final NotificationRepository notifications;
    private final NotificationStreamService notificationStream;

    public PortalService(UserRepository users, CollegeRepository colleges, StudentRepository students, CompanyRepository companies,
            DepartmentRepository departments, SkillRepository skills, StudentSkillRepository studentSkills,
            CompanyRequiredSkillRepository requiredSkills, InternshipRepository internships, PlacementRepository placements,
            ApplicationRepository applications, NotificationRepository notifications) {
        this(users, colleges, students, companies, departments, skills, studentSkills, requiredSkills,
                internships, placements, applications, notifications, new NotificationStreamService());
    }

    @Autowired
    public PortalService(UserRepository users, CollegeRepository colleges, StudentRepository students, CompanyRepository companies,
            DepartmentRepository departments, SkillRepository skills, StudentSkillRepository studentSkills,
            CompanyRequiredSkillRepository requiredSkills, InternshipRepository internships, PlacementRepository placements,
            ApplicationRepository applications, NotificationRepository notifications, NotificationStreamService notificationStream) {
        this.users = users; this.colleges = colleges; this.students = students; this.companies = companies;
        this.departments = departments; this.skills = skills; this.studentSkills = studentSkills;
        this.requiredSkills = requiredSkills; this.internships = internships; this.placements = placements;
        this.applications = applications; this.notifications = notifications; this.notificationStream = notificationStream;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> profile(Long userId) {
        User user = user(userId);
        Map<String, Object> result = map("userId", user.id, "email", user.email, "role", user.role);
        switch (user.role) {
            case "COLLEGE" -> colleges.findByUser_Id(userId).ifPresent(c -> result.putAll(map("id", c.id, "collegeName", c.collegeName,
                    "collegeId", c.collegeId, "universityName", c.universityName, "address", c.address,
                    "contactNumber", c.contactNumber, "website", c.website, "description", c.description,
                    "logoUrl", c.logoUrl, "facultyCount", c.facultyCount, "demoData", c.demoData,
                    "departments", departments.findByCollege_Id(c.id).stream()
                            .map(d -> map("id", d.id, "name", d.name, "description", d.description)).toList())));
            case "STUDENT" -> students.findByUser_Id(userId).ifPresent(s -> result.putAll(map("id", s.id, "fullName", s.fullName,
                    "rollNumber", s.rollNumber, "collegeName", s.collegeName, "branch", s.branch,
                    "department", s.department == null || s.department.isBlank() ? s.branch : s.department,
                    "course", s.course, "yearOfStudy", s.yearOfStudy, "phoneNumber", s.phoneNumber,
                    "cgpa", s.cgpa, "batch", s.batch, "semester", s.semester,
                    "attendancePercentage", s.attendancePercentage, "activeBacklogs", s.activeBacklogs,
                    "placementStatus", s.placementStatus, "demoData", s.demoData, "profilePhotoUrl", s.profilePhotoUrl,
                    "skills", studentSkills.findByStudent_Id(s.id).stream().map(ss -> ss.skill.name).toList())));
            case "COMPANY" -> companies.findByUser_Id(userId).ifPresent(c -> result.putAll(map("id", c.id, "companyName", c.companyName,
                    "industryType", c.industryType, "website", c.website, "location", c.location,
                    "contactNumber", c.contactNumber, "description", c.description, "logoUrl", c.logoUrl,
                    "hrName", c.hrName, "demoData", c.demoData)));
            case "ADMIN" -> result.putAll(map("displayName", "Platform Administrator",
                    "organization", "SkillBridge Central Administration",
                    "demoData", user.demoData));
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unsupported account type");
        }
        return result;
    }

    @Transactional
    public Map<String, Object> updateProfile(Long userId, ProfileUpdate request) {
        User user = user(userId);
        switch (user.role) {
            case "COLLEGE" -> {
                College c = collegeFor(userId);
                if (request.address() != null) c.address = requiredText("Address", request.address());
                if (request.contactNumber() != null) c.contactNumber = requiredText("Phone number", request.contactNumber());
                if (request.universityName() != null) c.universityName = requiredText("University name", request.universityName());
                if (request.website() != null) c.website = optionalText(request.website());
                if (request.description() != null) c.description = optionalText(request.description());
                if (request.logoUrl() != null) c.logoUrl = imageUrl(request.logoUrl());
                colleges.save(c);
            }
            case "STUDENT" -> {
                Student s = studentFor(userId);
                if (request.fullName() != null) s.fullName = requiredText("Full name", request.fullName());
                String phoneNumber = request.phoneNumber() == null ? request.contactNumber() : request.phoneNumber();
                if (phoneNumber != null) s.phoneNumber = requiredText("Phone number", phoneNumber);
                if (request.department() != null) {
                    s.department = optionalText(request.department());
                    if (s.department != null) s.branch = s.department;
                }
                if (request.course() != null) s.course = optionalText(request.course());
                if (request.yearOfStudy() != null) s.yearOfStudy = request.yearOfStudy();
                if (request.cgpa() != null) s.cgpa = request.cgpa();
                if (request.profilePhotoUrl() != null) s.profilePhotoUrl = imageUrl(request.profilePhotoUrl());
                students.save(s);
            }
            case "COMPANY" -> {
                Company c = companyFor(userId);
                if (request.companyName() != null) c.companyName = requiredText("Company name", request.companyName());
                if (request.industryType() != null) c.industryType = requiredText("Industry", request.industryType());
                if (request.website() != null) c.website = optionalText(request.website());
                if (request.location() != null) c.location = requiredText("Location", request.location());
                if (request.contactNumber() != null) c.contactNumber = requiredText("Phone number", request.contactNumber());
                if (request.description() != null) c.description = optionalText(request.description());
                if (request.logoUrl() != null) c.logoUrl = imageUrl(request.logoUrl());
                companies.save(c);
            }
        }
        return profile(userId);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> companyOpportunities(Long userId) {
        Company company = companyFor(userId);
        return map("internships", internships.findByCompany_Id(company.id).stream().map(this::internshipView).toList(),
                "placements", placements.findByCompany_Id(company.id).stream().map(this::placementView).toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> dashboard(Long userId) {
        User user = user(userId);
        return switch (user.role) {
            case "STUDENT" -> studentDashboard(studentFor(userId));
            case "COLLEGE" -> collegeDashboard(collegeFor(userId));
            case "COMPANY" -> companyDashboard(companyFor(userId));
            case "ADMIN" -> map("totalUsers", users.count(), "totalColleges", colleges.count(),
                    "totalStudents", students.count(), "totalCompanies", companies.count(),
                    "totalInternships", internships.count(), "totalPlacements", placements.count(),
                    "totalApplications", applications.count());
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unsupported account type");
        };
    }

    private Map<String, Object> studentDashboard(Student student) {
        List<StudentSkill> mine = studentSkills.findByStudent_Id(student.id);
        Set<String> names = mine.stream().map(ss -> normalize(ss.skill.name)).collect(Collectors.toSet());
        Map<String, String> targetNames = skillNames(requiredSkills.findAll().stream().map(rs -> rs.skill.name).toList());
        Set<String> target = targetNames.keySet();
        Set<String> matching = new LinkedHashSet<>(names); matching.retainAll(target);
        Set<String> missing = new LinkedHashSet<>(target); missing.removeAll(names);
        int percent = target.isEmpty() ? 0 : (int) Math.round(matching.size() * 100.0 / target.size());
        Set<String> matchingNames = displaySkillNames(matching, targetNames);
        Set<String> missingNames = displaySkillNames(missing, targetNames);
        return map("profile", profile(student.user.id), "skills", mine.stream().map(this::studentSkillView).toList(),
                "matchingSkills", matchingNames, "missingSkills", missingNames, "recommendedSkills", missingNames.stream().limit(5).toList(),
                "matchingPercentage", percent, "internships", internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now()).size(),
                "placements", placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now()).size(),
                "applications", applications.findByStudent_IdOrderByAppliedAtDesc(student.id).size(),
                "cgpa", student.cgpa, "attendancePercentage", student.attendancePercentage,
                "activeBacklogs", student.activeBacklogs, "semester", student.semester,
                "earnedCredits", student.semester == null ? 0 : student.semester * 20,
                "placementReadiness", readinessScore(student.cgpa, student.attendancePercentage, percent));
    }

    private Map<String, Object> collegeDashboard(College college) {
        List<Student> studentsInCollege = students.findByCollegeNameContainingIgnoreCase(college.collegeName);
        List<Long> studentIds = studentsInCollege.stream().map(s -> s.id).toList();
        List<String> targetSkills = requiredSkills.findAll().stream().map(rs -> rs.skill.name).toList();
        long withSkills = studentIds.stream().filter(id -> !studentSkills.findByStudent_Id(id).isEmpty()).count();
        Set<Long> studentIdSet = new HashSet<>(studentIds);
        long selected = applications.findAll().stream().filter(a -> studentIdSet.contains(a.student.id)
                && a.status.equalsIgnoreCase("SELECTED")).count();
        double averageCgpa = studentsInCollege.stream().map(s -> s.cgpa).filter(Objects::nonNull)
                .mapToDouble(java.math.BigDecimal::doubleValue).average().orElse(0);
        double averageAttendance = studentsInCollege.stream().map(s -> s.attendancePercentage).filter(Objects::nonNull)
                .mapToDouble(java.math.BigDecimal::doubleValue).average().orElse(0);
        long placedStudents = studentsInCollege.stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
        return map("totalStudents", studentsInCollege.size(), "totalDepartments", departments.findByCollege_Id(college.id).size(),
                "studentsWithSkills", withSkills,
                "availableInternships", internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now()).size(),
                "placementOpportunities", placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now()).size(),
                "selectedStudents", selected, "facultyCount", college.facultyCount == null ? 0 : college.facultyCount,
                "averageCgpa", Math.round(averageCgpa * 100.0) / 100.0,
                "attendancePercentage", Math.round(averageAttendance * 100.0) / 100.0,
                "placementPercentage", studentsInCollege.isEmpty() ? 0
                        : Math.round(placedStudents * 10000.0 / studentsInCollege.size()) / 100.0,
                "activeCompanies", companies.count(),
                "students", studentsInCollege.stream().map(s -> studentView(s, true, targetSkills)).toList());
    }

    private Map<String, Object> companyDashboard(Company company) {
        List<Internship> companyInternships = internships.findByCompany_Id(company.id);
        List<Placement> companyPlacements = placements.findByCompany_Id(company.id);
        List<Long> internshipIds = companyInternships.stream().map(i -> i.id).toList();
        List<Long> placementIds = companyPlacements.stream().map(p -> p.id).toList();
        long applicationCount = countFor("INTERNSHIP", internshipIds)
                + countFor("PLACEMENT", placementIds);
        long shortlisted = countShortlisted("INTERNSHIP", internshipIds)
                + countShortlisted("PLACEMENT", placementIds);
        Set<String> owned = new HashSet<>();
        internshipIds.forEach(id -> owned.add("INTERNSHIP:" + id));
        placementIds.forEach(id -> owned.add("PLACEMENT:" + id));
        List<Application> companyApplications = applications.findAll().stream()
                .filter(a -> owned.contains(a.opportunityType + ":" + a.opportunityId)).toList();
        Map<String, Long> stages = new LinkedHashMap<>();
        for (String status : List.of("APPLIED", "UNDER_REVIEW", "SHORTLISTED", "INTERVIEW", "SELECTED", "REJECTED"))
            stages.put(status, companyApplications.stream().filter(a -> a.status.equalsIgnoreCase(status)).count());
        String topPackage = companyPlacements.stream()
                .filter(p -> packageValue(p.salaryPackage) > 0)
                .max(Comparator.comparingDouble(p -> packageValue(p.salaryPackage)))
                .map(p -> p.salaryPackage).orElse("—");
        return map("jobOpportunities", companyPlacements.size(), "internshipOpportunities", companyInternships.size(),
                "totalApplications", applicationCount, "shortlistedStudents", shortlisted,
                "selectedCandidates", stages.get("SELECTED"), "topCtcPackage", topPackage,
                "applicationStages", stages, "applications", companyApplications.stream().map(this::applicationView).toList());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listDepartments(Long userId) {
        College c = collegeFor(userId);
        return departments.findByCollege_Id(c.id).stream().map(d -> map("id", d.id, "name", d.name, "description", d.description)).toList();
    }

    @Transactional
    public Map<String, Object> addDepartment(Long userId, DepartmentRequest request) {
        Department d = new Department(); d.college = collegeFor(userId); d.name = request.name().trim(); d.description = request.description();
        departments.save(d);
        return map("id", d.id, "name", d.name, "description", d.description);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listStudents(Long userId, String query, String branch, String skill) {
        User user = user(userId);
        List<Student> candidates;
        List<String> targetSkills;
        if (user.role.equals("COLLEGE")) {
            candidates = students.findByCollegeNameContainingIgnoreCase(collegeFor(userId).collegeName);
            targetSkills = requiredSkills.findAll().stream().map(rs -> rs.skill.name).toList();
        } else if (user.role.equals("COMPANY")) {
            candidates = students.findAll();
            targetSkills = requiredSkills.findByCompany_Id(companyFor(userId).id).stream().map(rs -> rs.skill.name).toList();
        }
        else throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only colleges and companies can search students");
        return candidates.stream()
                .filter(s -> query == null || query.isBlank() || (s.fullName + " " + s.collegeName + " " + s.branch).toLowerCase().contains(query.toLowerCase())
                        || studentSkills.findByStudent_Id(s.id).stream().anyMatch(ss -> ss.skill.name.toLowerCase().contains(query.toLowerCase())))
                .filter(s -> branch == null || branch.isBlank() || s.branch.equalsIgnoreCase(branch))
                .filter(s -> skill == null || skill.isBlank() || studentSkills.findByStudent_Id(s.id).stream()
                        .anyMatch(ss -> ss.skill.name.equalsIgnoreCase(skill)))
                .map(s -> studentView(s, true, targetSkills)).toList();
    }

    @Transactional
    public Map<String, Object> addStudentSkill(Long userId, SkillRequest request) {
        Student student = studentFor(userId);
        String category = normalizeCategory(request.category());
        Skill skill = skills.findByNameIgnoreCaseAndCategoryIgnoreCase(request.name().trim(), category)
                .orElseGet(() -> { Skill created = new Skill(); created.name = request.name().trim(); created.category = category; return skills.save(created); });
        if (studentSkills.existsByStudent_IdAndSkill_Id(student.id, skill.id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That skill is already in your profile");
        StudentSkill entry = new StudentSkill(); entry.student = student; entry.skill = skill;
        if (request.proficiency() != null && !request.proficiency().isBlank()) entry.proficiency = request.proficiency();
        return studentSkillView(studentSkills.save(entry));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listStudentSkills(Long userId) {
        Student student = studentFor(userId);
        return studentSkills.findByStudent_Id(student.id).stream().map(this::studentSkillView).toList();
    }

    @Transactional
    public Map<String, Object> addRequiredSkill(Long userId, SkillRequest request) {
        Company company = companyFor(userId);
        String category = normalizeCategory(request.category());
        Skill skill = skills.findByNameIgnoreCaseAndCategoryIgnoreCase(request.name().trim(), category)
                .orElseGet(() -> { Skill created = new Skill(); created.name = request.name().trim(); created.category = category; return skills.save(created); });
        if (requiredSkills.existsByCompany_IdAndSkill_Id(company.id, skill.id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That required skill is already listed");
        CompanyRequiredSkill link = new CompanyRequiredSkill(); link.company = company; link.skill = skill;
        return map("id", requiredSkills.save(link).id, "name", skill.name, "category", skill.category);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listRequiredSkills(Long userId) {
        Company company = companyFor(userId);
        return requiredSkills.findByCompany_Id(company.id).stream()
                .map(link -> map("id", link.id, "name", link.skill.name, "category", link.skill.category)).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> skillMatch(Long userId, Long companyId) {
        Student student = studentFor(userId);
        Set<String> mine = studentSkills.findByStudent_Id(student.id).stream().map(ss -> normalize(ss.skill.name)).collect(Collectors.toCollection(LinkedHashSet::new));
        List<String> needed = companyId == null
                ? requiredSkills.findAll().stream().map(rs -> rs.skill.name).toList()
                : requiredSkills.findByCompany_Id(companyId).stream().map(rs -> rs.skill.name).toList();
        Map<String, String> targetNames = skillNames(needed);
        Set<String> target = targetNames.keySet();
        Set<String> matches = new LinkedHashSet<>(mine); matches.retainAll(target);
        Set<String> missing = new LinkedHashSet<>(target); missing.removeAll(mine);
        int percentage = target.isEmpty() ? 0 : (int) Math.round(matches.size() * 100.0 / target.size());
        Set<String> matchingNames = displaySkillNames(matches, targetNames);
        Set<String> missingNames = displaySkillNames(missing, targetNames);
        return map("matchingSkills", matchingNames, "missingSkills", missingNames, "recommendedSkills", missingNames.stream().limit(5).toList(),
                "matchingPercentage", percentage, "totalRequired", target.size(), "matchedCount", matches.size());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listInternships(Long userId) {
        return internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now()).stream().map(this::internshipView).toList();
    }

    @Transactional
    public Map<String, Object> addInternship(Long userId, InternshipRequest request) {
        Internship item = new Internship(); item.company = companyFor(userId); item.title = request.title();
        item.requiredSkills = request.requiredSkills(); item.duration = request.duration(); item.eligibility = request.eligibility();
        item.description = request.description(); item.deadline = request.deadline();
        item.minCgpa = request.minCgpa(); item.stipend = request.stipend();
        return internshipView(internships.save(item));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listPlacements(Long userId) {
        return placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now()).stream().map(this::placementView).toList();
    }

    @Transactional
    public Map<String, Object> addPlacement(Long userId, PlacementRequest request) {
        Placement item = new Placement(); item.company = companyFor(userId); item.title = request.title();
        item.requiredSkills = request.requiredSkills(); item.qualification = request.qualification();
        item.eligibleBranches = request.eligibleBranches(); item.salaryPackage = request.salaryPackage();
        item.location = request.location(); item.deadline = request.deadline(); item.description = request.description();
        item.minCgpa = request.minCgpa(); item.maxBacklogs = request.maxBacklogs(); item.graduationYear = request.graduationYear();
        return placementView(placements.save(item));
    }

    @Transactional
    public Map<String, Object> apply(Long userId, ApplyRequest request) {
        Student student = studentFor(userId);
        String type = request.opportunityType().toUpperCase(Locale.ROOT);
        if (!type.equals("INTERNSHIP") && !type.equals("PLACEMENT"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Opportunity type must be INTERNSHIP or PLACEMENT");
        if (type.equals("INTERNSHIP") && !internships.existsById(request.opportunityId())
                || type.equals("PLACEMENT") && !placements.existsById(request.opportunityId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Opportunity not found");
        if (applications.findByStudent_IdAndOpportunityTypeAndOpportunityId(student.id, type, request.opportunityId()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this opportunity");
        Application application = new Application(); application.student = student; application.opportunityType = type;
        application.opportunityId = request.opportunityId();
        Application saved = applications.save(application);
        Company company = type.equals("INTERNSHIP") ? internships.findById(request.opportunityId()).orElseThrow().company
                : placements.findById(request.opportunityId()).orElseThrow().company;
        pushNotification(company.user, student.fullName + " applied for " + type.toLowerCase(Locale.ROOT) + " #" + request.opportunityId());
        return applicationView(saved);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listApplications(Long userId) {
        User user = user(userId);
        if (user.role.equals("STUDENT"))
            return applications.findByStudent_IdOrderByAppliedAtDesc(studentFor(userId).id).stream().map(this::applicationView).toList();
        if (user.role.equals("COMPANY")) {
            Company company = companyFor(userId);
            Set<String> owned = new HashSet<>();
            internships.findByCompany_Id(company.id).forEach(i -> owned.add("INTERNSHIP:" + i.id));
            placements.findByCompany_Id(company.id).forEach(p -> owned.add("PLACEMENT:" + p.id));
            return applications.findAll().stream().filter(a -> owned.contains(a.opportunityType + ":" + a.opportunityId))
                    .map(this::applicationView).toList();
        }
        if (user.role.equals("COLLEGE")) {
            Set<Long> studentIds = students.findByCollegeNameContainingIgnoreCase(collegeFor(userId).collegeName).stream()
                    .map(s -> s.id).collect(Collectors.toSet());
            return applications.findAll().stream().filter(a -> studentIds.contains(a.student.id)).map(this::applicationView).toList();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Applications are not available for this account type");
    }

    @Transactional
    public Map<String, Object> updateApplication(Long userId, Long applicationId, StatusRequest request) {
        Company company = companyFor(userId);
        Application app = applications.findById(applicationId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        boolean owns = app.opportunityType.equals("INTERNSHIP")
                ? internships.findById(app.opportunityId).map(i -> i.company.id.equals(company.id)).orElse(false)
                : placements.findById(app.opportunityId).map(p -> p.company.id.equals(company.id)).orElse(false);
        if (!owns) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot update this application");
        String status = request.status().toUpperCase(Locale.ROOT);
        if (!Set.of("APPLIED", "UNDER_REVIEW", "SHORTLISTED", "INTERVIEW", "SELECTED", "REJECTED").contains(status))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be APPLIED, UNDER_REVIEW, SHORTLISTED, INTERVIEW, SELECTED or REJECTED");
        app.status = status;
        Application saved = applications.save(app);
        if ("SELECTED".equals(status)) {
            app.student.placementStatus = "PLACED";
            students.save(app.student);
        }
        pushNotification(app.student.user, "Your " + app.opportunityType.toLowerCase(Locale.ROOT)
                + " application status is " + status.toLowerCase(Locale.ROOT) + ".");
        return applicationView(saved);
    }

    @Transactional
    public void pushNotification(User recipient, String message) {
        Notification notification = new Notification();
        notification.user = recipient;
        notification.message = message.length() > 500 ? message.substring(0, 500) : message;
        Notification saved = notifications.save(notification);
        notificationStream.publish(recipient.id, map("id", saved.id, "message", saved.message,
                "createdAt", saved.createdAt, "read", saved.read));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listNotifications(Long userId) {
        return notifications.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(n -> map("id", n.id, "message", n.message, "createdAt", n.createdAt, "read", n.read)).toList();
    }

    @Transactional
    public Map<String, Object> markNotificationRead(Long userId, Long notificationId) {
        Notification n = notifications.findById(notificationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!n.user.id.equals(userId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Notification does not belong to your account");
        n.read = true;
        notifications.save(n);
        return map("id", n.id, "message", n.message, "createdAt", n.createdAt, "read", n.read);
    }

    @Transactional
    public Map<String, Object> markAllNotificationsRead(Long userId) {
        List<Notification> list = notifications.findByUser_IdOrderByCreatedAtDesc(userId);
        int updated = 0;
        for (Notification n : list) {
            if (!n.read) { n.read = true; updated++; }
        }
        if (updated > 0) notifications.saveAll(list);
        return map("updated", updated);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listColleges() {
        return colleges.findAll().stream().map(c -> map("id", c.id, "collegeName", c.collegeName,
                "collegeId", c.collegeId, "universityName", c.universityName, "address", c.address,
                "email", c.user.email)).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listCompanies() {
        return companies.findAll().stream().map(c -> map("id", c.id, "companyName", c.companyName,
                "industryType", c.industryType, "website", c.website, "location", c.location,
                "email", c.user.email, "contactNumber", c.contactNumber)).toList();
    }

    private Map<String, Object> studentView(Student student, boolean includeSkills, List<String> targetSkills) {
        Map<String, Object> result = map("id", student.id, "fullName", student.fullName, "rollNumber", student.rollNumber,
                "collegeName", student.collegeName, "branch", student.branch, "yearOfStudy", student.yearOfStudy,
                "email", student.user.email, "cgpa", student.cgpa, "attendancePercentage", student.attendancePercentage,
                "activeBacklogs", student.activeBacklogs == null ? 0 : student.activeBacklogs,
                "batch", student.batch, "placementStatus", student.placementStatus,
                "verificationStatus", student.verificationStatus == null ? "PENDING" : student.verificationStatus,
                "demoData", student.demoData);
        if (includeSkills) {
            Set<String> own = studentSkills.findByStudent_Id(student.id).stream().map(ss -> normalize(ss.skill.name)).collect(Collectors.toSet());
            Map<String, String> targetNames = skillNames(targetSkills);
            Set<String> target = targetNames.keySet();
            Set<String> missing = new LinkedHashSet<>(target); missing.removeAll(own);
            Set<String> matched = new LinkedHashSet<>(target); matched.removeAll(missing);
            result.put("skills", studentSkills.findByStudent_Id(student.id).stream().map(ss -> ss.skill.name).toList());
            result.put("missingSkills", displaySkillNames(missing, targetNames));
            result.put("matchingPercentage", target.isEmpty() ? 0 : (int) Math.round(matched.size() * 100.0 / target.size()));
        }
        return result;
    }
    private Map<String, Object> studentSkillView(StudentSkill entry) {
        return map("id", entry.id, "skillId", entry.skill.id, "name", entry.skill.name,
                "category", entry.skill.category, "proficiency", entry.proficiency);
    }
    private Map<String, Object> internshipView(Internship i) {
        return map("id", i.id, "title", i.title, "companyId", i.company.id, "companyName", i.company.companyName,
                "requiredSkills", i.requiredSkills, "duration", i.duration, "eligibility", i.eligibility,
                "minCgpa", i.minCgpa, "stipend", i.stipend,
                "description", i.description, "deadline", i.deadline, "demoData", i.demoData);
    }
    private Map<String, Object> placementView(Placement p) {
        return map("id", p.id, "title", p.title, "companyId", p.company.id, "companyName", p.company.companyName,
                "requiredSkills", p.requiredSkills, "qualification", p.qualification, "eligibleBranches", p.eligibleBranches,
                "salaryPackage", p.salaryPackage, "location", p.location, "minCgpa", p.minCgpa,
                "maxBacklogs", p.maxBacklogs, "graduationYear", p.graduationYear,
                "deadline", p.deadline, "description", p.description, "demoData", p.demoData);
    }
    private Map<String, Object> applicationView(Application a) {
        Map<String, Object> result = map("id", a.id, "studentId", a.student.id, "studentName", a.student.fullName,
                "studentEmail", a.student.user.email, "branch", a.student.branch, "collegeName", a.student.collegeName,
                "opportunityType", a.opportunityType, "opportunityId", a.opportunityId, "status", a.status,
                "appliedAt", a.appliedAt, "demoData", a.demoData);
        if (a.opportunityType.equals("INTERNSHIP"))
            internships.findById(a.opportunityId).ifPresent(i -> result.put("opportunityTitle", i.title));
        else placements.findById(a.opportunityId).ifPresent(p -> result.put("opportunityTitle", p.title));
        return result;
    }
    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists"));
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
    private long countFor(String type, List<Long> ids) {
        return ids.isEmpty() ? 0 : applications.countByOpportunityTypeAndOpportunityIdIn(type, ids);
    }
    private long countShortlisted(String type, List<Long> ids) {
        return ids.isEmpty() ? 0 : applications.countByStatusIgnoreCaseAndOpportunityTypeAndOpportunityIdIn("SHORTLISTED", type, ids);
    }
    private static int readinessScore(java.math.BigDecimal cgpa, java.math.BigDecimal attendance, int skillMatch) {
        double gpaScore = cgpa == null ? 0 : Math.min(100, cgpa.doubleValue() * 10);
        double attendanceScore = attendance == null ? 0 : Math.min(100, attendance.doubleValue());
        return (int) Math.round(skillMatch * 0.5 + gpaScore * 0.25 + attendanceScore * 0.25);
    }
    private static double packageValue(String salaryPackage) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("^\\s*(\\d+(?:\\.\\d+)?)")
                .matcher(salaryPackage == null ? "" : salaryPackage);
        return matcher.find() ? Double.parseDouble(matcher.group(1)) : 0;
    }
    private static String normalizeCategory(String category) {
        String result = category.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("TECHNICAL", "SOFT").contains(result))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill category must be TECHNICAL or SOFT");
        return result;
    }
    private static String requiredText(String label, String value) {
        if (value.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " cannot be blank");
        return value.trim();
    }
    private static String optionalText(String value) {
        return value.isBlank() ? null : value.trim();
    }
    private static String imageUrl(String value) {
        String candidate = value.trim();
        if (candidate.isEmpty()) return null;
        if (candidate.matches("^assets/avatars/[a-zA-Z0-9_-]+\\.(jpg|jpeg|png|webp)$")) return candidate;
        try {
            java.net.URI uri = java.net.URI.create(candidate);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null)
                throw new IllegalArgumentException("Invalid image URL");
            return candidate;
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image URL must be a valid HTTPS URL or built-in AI avatar");
        }
    }
    private static String normalize(String value) { return value.trim().toLowerCase(Locale.ROOT); }
    private static Map<String, String> skillNames(List<String> names) {
        Map<String, String> result = new LinkedHashMap<>();
        names.forEach(name -> result.putIfAbsent(normalize(name), name.trim()));
        return result;
    }
    private static Set<String> displaySkillNames(Set<String> normalizedNames, Map<String, String> labels) {
        return normalizedNames.stream().map(labels::get).collect(Collectors.toCollection(LinkedHashSet::new));
    }
    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }
}
