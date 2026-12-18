package com.portal.service;

import com.portal.dto.PortalDtos.BroadcastNotificationRequest;
import com.portal.dto.PortalDtos.VerificationRequest;
import com.portal.entity.*;
import com.portal.repository.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {
    private final UserRepository users;
    private final CollegeRepository colleges;
    private final StudentRepository students;
    private final CompanyRepository companies;
    private final PlacementRepository placements;
    private final InternshipRepository internships;
    private final ApplicationRepository applications;
    private final SkillClassRepository skillClasses;
    private final SkillClassEnrollmentRepository enrollments;
    private final DataImportLogRepository importLogs;
    private final FacultyRepository faculty;
    private final PortalService portalService;

    public AdminService(UserRepository users, CollegeRepository colleges, StudentRepository students,
            CompanyRepository companies, PlacementRepository placements, InternshipRepository internships,
            ApplicationRepository applications, SkillClassRepository skillClasses,
            SkillClassEnrollmentRepository enrollments, DataImportLogRepository importLogs,
            FacultyRepository faculty, PortalService portalService) {
        this.users = users;
        this.colleges = colleges;
        this.students = students;
        this.companies = companies;
        this.placements = placements;
        this.internships = internships;
        this.applications = applications;
        this.skillClasses = skillClasses;
        this.enrollments = enrollments;
        this.importLogs = importLogs;
        this.faculty = faculty;
        this.portalService = portalService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> overview() {
        List<User> allUsers = users.findAll();
        List<College> allColleges = colleges.findAll();
        List<Student> allStudents = students.findAll();
        List<Company> allCompanies = companies.findAll();
        List<Placement> allJobs = placements.findAll();
        List<Internship> allInternships = internships.findAll();
        List<Application> allApps = applications.findAll();
        List<SkillClass> allClasses = skillClasses.findAllByOrderByScheduleDateAsc();
        List<DataImportLog> allImports = importLogs.findAll();

        long placedCount = allStudents.stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
        long verifiedCount = allStudents.stream().filter(s -> "VERIFIED".equalsIgnoreCase(s.verificationStatus)).count();
        double placementRate = allStudents.isEmpty() ? 0.0
                : Math.round(placedCount * 1000.0 / allStudents.size()) / 10.0;
        long demoCount = allStudents.stream().filter(s -> s.demoData).count()
                + allColleges.stream().filter(c -> c.demoData).count()
                + allCompanies.stream().filter(c -> c.demoData).count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", allUsers.size());
        stats.put("totalColleges", allColleges.size());
        stats.put("totalStudents", allStudents.size());
        stats.put("totalCompanies", allCompanies.size());
        stats.put("totalFaculty", faculty.count());
        stats.put("totalJobs", allJobs.size());
        stats.put("totalInternships", allInternships.size());
        stats.put("totalApplications", allApps.size());
        stats.put("placedStudents", placedCount);
        stats.put("verifiedStudents", verifiedCount);
        stats.put("placementRate", placementRate);
        stats.put("totalVirtualClasses", allClasses.size());
        stats.put("totalClassEnrollments", enrollments.count());
        stats.put("totalImportRuns", allImports.size());
        stats.put("demoRecordsCount", demoCount);

        Map<String, List<Student>> byBranch = allStudents.stream()
                .collect(Collectors.groupingBy(s -> s.branch == null || s.branch.isBlank() ? "Other" : s.branch));
        List<Map<String, Object>> departmentBreakdown = byBranch.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()))
                .limit(8)
                .map(entry -> {
                    int total = entry.getValue().size();
                    long placed = entry.getValue().stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
                    double rate = total == 0 ? 0.0 : Math.round(placed * 1000.0 / total) / 10.0;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("branch", entry.getKey());
                    row.put("students", total);
                    row.put("placed", placed);
                    row.put("placementRate", rate);
                    return row;
                }).toList();

        List<Map<String, Object>> collegeSummaries = listColleges(allColleges, allStudents);
        List<Map<String, Object>> companySummaries = listCompanies(allCompanies, allJobs, allInternships, allApps);
        List<Map<String, Object>> importHistory = allImports.stream()
                .sorted(Comparator.comparing((DataImportLog l) -> l.importedAt).reversed())
                .limit(10)
                .map(l -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", l.id);
                    row.put("collegeName", l.collegeName);
                    row.put("fileName", l.fileName);
                    row.put("fileType", l.fileType);
                    row.put("importedCount", l.importedCount);
                    row.put("duplicateCount", l.duplicateCount);
                    row.put("errorCount", l.errorCount);
                    row.put("importedAt", l.importedAt);
                    return row;
                }).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stats", stats);
        result.put("departments", departmentBreakdown);
        result.put("colleges", collegeSummaries);
        result.put("companies", companySummaries);
        result.put("recentImports", importHistory);
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listUsers(String roleFilter, String query) {
        Map<Long, College> collegeByUser = colleges.findAll().stream().collect(Collectors.toMap(c -> c.user.id, c -> c, (a, b) -> a));
        Map<Long, Student> studentByUser = students.findAll().stream().collect(Collectors.toMap(s -> s.user.id, s -> s, (a, b) -> a));
        Map<Long, Company> companyByUser = companies.findAll().stream().collect(Collectors.toMap(c -> c.user.id, c -> c, (a, b) -> a));

        String rFilter = roleFilter == null ? "" : roleFilter.trim().toUpperCase(Locale.ROOT);
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);

        return users.findAll().stream()
                .sorted(Comparator.comparing((User u) -> u.createdAt).reversed())
                .filter(u -> rFilter.isEmpty() || rFilter.equalsIgnoreCase(u.role))
                .map(u -> {
                    String displayName = "Platform Administrator";
                    String organization = "SkillBridge Central";
                    if ("COLLEGE".equals(u.role) && collegeByUser.containsKey(u.id)) {
                        College c = collegeByUser.get(u.id);
                        displayName = c.collegeName;
                        organization = c.universityName + " · " + c.address;
                    } else if ("STUDENT".equals(u.role) && studentByUser.containsKey(u.id)) {
                        Student s = studentByUser.get(u.id);
                        displayName = s.fullName;
                        organization = s.branch + " · " + s.collegeName;
                    } else if ("COMPANY".equals(u.role) && companyByUser.containsKey(u.id)) {
                        Company c = companyByUser.get(u.id);
                        displayName = c.companyName;
                        organization = c.industryType + " · " + c.location;
                    }
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", u.id);
                    row.put("email", u.email);
                    row.put("role", u.role);
                    row.put("displayName", displayName);
                    row.put("organization", organization);
                    row.put("demoData", u.demoData);
                    row.put("createdAt", u.createdAt);
                    return row;
                })
                .filter(row -> q.isEmpty()
                        || String.valueOf(row.get("email")).toLowerCase(Locale.ROOT).contains(q)
                        || String.valueOf(row.get("displayName")).toLowerCase(Locale.ROOT).contains(q)
                        || String.valueOf(row.get("organization")).toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listCollegesSummary() {
        return listColleges(colleges.findAll(), students.findAll());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listCompaniesSummary() {
        return listCompanies(companies.findAll(), placements.findAll(), internships.findAll(), applications.findAll());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listStudentsForAdmin(String query, String status) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String st = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        return students.findAll().stream()
                .filter(s -> q.isEmpty()
                        || s.fullName.toLowerCase(Locale.ROOT).contains(q)
                        || s.rollNumber.toLowerCase(Locale.ROOT).contains(q)
                        || s.collegeName.toLowerCase(Locale.ROOT).contains(q)
                        || s.branch.toLowerCase(Locale.ROOT).contains(q)
                        || s.user.email.toLowerCase(Locale.ROOT).contains(q))
                .filter(s -> st.isEmpty() || st.equalsIgnoreCase(s.verificationStatus == null ? "PENDING" : s.verificationStatus))
                .map(s -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", s.id);
                    row.put("fullName", s.fullName);
                    row.put("rollNumber", s.rollNumber);
                    row.put("email", s.user.email);
                    row.put("collegeName", s.collegeName);
                    row.put("branch", s.branch);
                    row.put("yearOfStudy", s.yearOfStudy);
                    row.put("cgpa", s.cgpa);
                    row.put("attendancePercentage", s.attendancePercentage);
                    row.put("verificationStatus", s.verificationStatus == null ? "PENDING" : s.verificationStatus);
                    row.put("placementStatus", s.placementStatus == null ? "UNPLACED" : s.placementStatus);
                    row.put("demoData", s.demoData);
                    return row;
                }).toList();
    }

    @Transactional
    public Map<String, Object> updateStudentVerification(Long studentId, VerificationRequest request) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PENDING", "VERIFIED", "FLAGGED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be PENDING, VERIFIED, or FLAGGED");
        }
        student.verificationStatus = status;
        student.verificationNotes = request.notes() == null ? null : request.notes().trim();
        students.save(student);
        portalService.pushNotification(student.user,
                "Platform Administrator updated your background verification status to " + status + ".");
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", student.id);
        row.put("fullName", student.fullName);
        row.put("verificationStatus", student.verificationStatus);
        row.put("verificationNotes", student.verificationNotes);
        return row;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listAllOpportunities() {
        List<Map<String, Object>> jobRows = placements.findAll().stream().map(p -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", p.id);
            row.put("type", "PLACEMENT");
            row.put("title", p.title);
            row.put("companyName", p.company.companyName);
            row.put("packageOrStipend", p.salaryPackage);
            row.put("location", p.location);
            row.put("deadline", p.deadline);
            row.put("requiredSkills", p.requiredSkills);
            return row;
        }).toList();

        List<Map<String, Object>> intRows = internships.findAll().stream().map(i -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", i.id);
            row.put("type", "INTERNSHIP");
            row.put("title", i.title);
            row.put("companyName", i.company.companyName);
            row.put("packageOrStipend", i.stipend == null || i.stipend.isBlank() ? i.duration : i.stipend);
            row.put("location", i.duration);
            row.put("deadline", i.deadline);
            row.put("requiredSkills", i.requiredSkills);
            return row;
        }).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("placements", jobRows);
        result.put("internships", intRows);
        return result;
    }

    @Transactional
    public Map<String, Object> broadcastNotification(BroadcastNotificationRequest request) {
        String target = request.targetRole().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ALL", "STUDENT", "COLLEGE", "COMPANY", "ADMIN").contains(target)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target role must be ALL, STUDENT, COLLEGE, or COMPANY");
        }
        String text = request.message().trim();
        List<User> recipients = "ALL".equals(target)
                ? users.findAll()
                : users.findAll().stream().filter(u -> target.equalsIgnoreCase(u.role)).toList();
        for (User recipient : recipients) {
            portalService.pushNotification(recipient, "[Admin Announcement] " + text);
        }
        return Map.of("targetRole", target, "recipientCount", recipients.size(), "message", text);
    }

    private List<Map<String, Object>> listColleges(List<College> allColleges, List<Student> allStudents) {
        return allColleges.stream().map(c -> {
            String colLower = c.collegeName.toLowerCase(Locale.ROOT);
            List<Student> colStudents = allStudents.stream()
                    .filter(s -> s.collegeName != null && s.collegeName.toLowerCase(Locale.ROOT).contains(colLower))
                    .toList();
            long placed = colStudents.stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
            long verified = colStudents.stream().filter(s -> "VERIFIED".equalsIgnoreCase(s.verificationStatus)).count();
            double avgCgpa = colStudents.stream().map(s -> s.cgpa).filter(Objects::nonNull)
                    .mapToDouble(BigDecimal::doubleValue).average().orElse(0.0);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", c.id);
            row.put("collegeName", c.collegeName);
            row.put("collegeId", c.collegeId);
            row.put("universityName", c.universityName);
            row.put("address", c.address);
            row.put("email", c.user.email);
            row.put("facultyCount", c.facultyCount == null ? 0 : c.facultyCount);
            row.put("studentCount", colStudents.size());
            row.put("placedCount", placed);
            row.put("verifiedCount", verified);
            row.put("avgCgpa", Math.round(avgCgpa * 100.0) / 100.0);
            row.put("placementRate", colStudents.isEmpty() ? 0.0 : Math.round(placed * 1000.0 / colStudents.size()) / 10.0);
            row.put("demoData", c.demoData);
            return row;
        }).toList();
    }

    private List<Map<String, Object>> listCompanies(List<Company> allCompanies, List<Placement> allJobs,
            List<Internship> allInternships, List<Application> allApps) {
        return allCompanies.stream().map(c -> {
            List<Long> jobIds = allJobs.stream().filter(p -> p.company.id.equals(c.id)).map(p -> p.id).toList();
            List<Long> intIds = allInternships.stream().filter(i -> i.company.id.equals(c.id)).map(i -> i.id).toList();
            long apps = allApps.stream().filter(a ->
                    ("PLACEMENT".equalsIgnoreCase(a.opportunityType) && jobIds.contains(a.opportunityId))
                    || ("INTERNSHIP".equalsIgnoreCase(a.opportunityType) && intIds.contains(a.opportunityId)))
                    .count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", c.id);
            row.put("companyName", c.companyName);
            row.put("industryType", c.industryType);
            row.put("location", c.location);
            row.put("email", c.user.email);
            row.put("jobsCount", jobIds.size());
            row.put("internshipsCount", intIds.size());
            row.put("applicationsCount", apps);
            row.put("demoData", c.demoData);
            return row;
        }).toList();
    }
}
