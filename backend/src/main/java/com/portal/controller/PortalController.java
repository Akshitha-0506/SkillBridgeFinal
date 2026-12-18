package com.portal.controller;

import com.portal.dto.PortalDtos.*;
import com.portal.repository.InternshipRepository;
import com.portal.repository.PlacementRepository;
import com.portal.service.AdminService;
import com.portal.service.AssistantService;
import com.portal.service.CareerIntelligenceService;
import com.portal.service.DataManagementService;
import com.portal.service.JwtService;
import com.portal.service.NotificationStreamService;
import com.portal.service.PortalService;
import com.portal.service.SkillClassService;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api")
public class PortalController {
    private final PortalService portal;
    private final AssistantService assistant;
    private final CareerIntelligenceService career;
    private final NotificationStreamService notificationStream;
    private final DataManagementService dataMgmt;
    private final InternshipRepository internshipRepo;
    private final PlacementRepository placementRepo;
    private final SkillClassService skillClasses;
    private final AdminService admin;
    public PortalController(PortalService portal, AssistantService assistant,
            CareerIntelligenceService career, NotificationStreamService notificationStream,
            DataManagementService dataMgmt, InternshipRepository internshipRepo,
            PlacementRepository placementRepo, SkillClassService skillClasses, AdminService admin) {
        this.portal = portal;
        this.assistant = assistant;
        this.career = career;
        this.notificationStream = notificationStream;
        this.dataMgmt = dataMgmt;
        this.internshipRepo = internshipRepo;
        this.placementRepo = placementRepo;
        this.skillClasses = skillClasses;
        this.admin = admin;
    }

    @GetMapping("/profile")
    public Map<String, Object> profile(Authentication auth) { return portal.profile(identity(auth).userId()); }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(Authentication auth, @Valid @RequestBody ProfileUpdate request) {
        return portal.updateProfile(identity(auth).userId(), request);
    }

    @PostMapping("/assistant/chat")
    public AssistantResponse assistantChat(Authentication auth, @Valid @RequestBody AssistantRequest request) {
        JwtService.Identity current = identity(auth);
        return assistant.answer(current.userId(), current.role(), request.message());
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Authentication auth) { return portal.dashboard(identity(auth).userId()); }

    @GetMapping("/departments")
    public List<Map<String, Object>> departments(Authentication auth) {
        requireRole(auth, "COLLEGE");
        return portal.listDepartments(identity(auth).userId());
    }

    @PostMapping("/departments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addDepartment(Authentication auth, @Valid @RequestBody DepartmentRequest request) {
        requireRole(auth, "COLLEGE");
        return portal.addDepartment(identity(auth).userId(), request);
    }

    @GetMapping("/students")
    public List<Map<String, Object>> students(Authentication auth, @RequestParam(required = false) String q,
            @RequestParam(required = false) String branch, @RequestParam(required = false) String skill) {
        requireOneOf(auth, "COLLEGE", "COMPANY");
        return portal.listStudents(identity(auth).userId(), q, branch, skill);
    }

    @GetMapping("/students/paged")
    public Map<String, Object> studentsPaged(Authentication auth, @RequestParam(required = false) String q,
            @RequestParam(required = false) String branch, @RequestParam(required = false) String skill,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        requireOneOf(auth, "COLLEGE", "COMPANY");
        List<Map<String, Object>> all = portal.listStudents(identity(auth).userId(), q, branch, skill);
        return paginate(all, page, size);
    }

    @GetMapping("/skills/student")
    public List<Map<String, Object>> studentSkills(Authentication auth) {
        requireRole(auth, "STUDENT");
        return portal.listStudentSkills(identity(auth).userId());
    }

    @PostMapping("/skills/student")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addStudentSkill(Authentication auth, @Valid @RequestBody SkillRequest request) {
        requireRole(auth, "STUDENT");
        return portal.addStudentSkill(identity(auth).userId(), request);
    }

    @GetMapping("/skills/required")
    public List<Map<String, Object>> requiredSkills(Authentication auth) {
        requireRole(auth, "COMPANY");
        return portal.listRequiredSkills(identity(auth).userId());
    }

    @PostMapping("/skills/required")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addRequiredSkill(Authentication auth, @Valid @RequestBody SkillRequest request) {
        requireRole(auth, "COMPANY");
        return portal.addRequiredSkill(identity(auth).userId(), request);
    }

    @GetMapping("/skills/match")
    public Map<String, Object> skillMatch(Authentication auth, @RequestParam(required = false) Long companyId) {
        requireRole(auth, "STUDENT");
        return portal.skillMatch(identity(auth).userId(), companyId);
    }

    // ---------- Virtual Classes & Skill Learning (Colleges & Companies -> Students) ----------
    @GetMapping("/skill-classes")
    public List<Map<String, Object>> listSkillClasses(Authentication auth) {
        return skillClasses.listSkillClasses(identity(auth).userId());
    }

    @PostMapping("/skill-classes")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createSkillClass(Authentication auth, @Valid @RequestBody SkillClassRequest request) {
        requireOneOf(auth, "COMPANY", "COLLEGE");
        return skillClasses.createSkillClass(identity(auth).userId(), request);
    }

    @PutMapping("/skill-classes/{id}")
    public Map<String, Object> updateSkillClass(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody SkillClassRequest request) {
        requireOneOf(auth, "COMPANY", "COLLEGE");
        return skillClasses.updateSkillClass(identity(auth).userId(), id, request);
    }

    @DeleteMapping("/skill-classes/{id}")
    public Map<String, Object> deleteSkillClass(Authentication auth, @PathVariable Long id) {
        requireOneOf(auth, "COMPANY", "COLLEGE");
        return skillClasses.deleteSkillClass(identity(auth).userId(), id);
    }

    @GetMapping("/skill-classes/{id}/registrations")
    public List<Map<String, Object>> skillClassRegistrations(Authentication auth, @PathVariable Long id) {
        requireOneOf(auth, "COMPANY", "COLLEGE");
        return skillClasses.listClassRegistrations(identity(auth).userId(), id);
    }

    @PostMapping("/skill-classes/{id}/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> enrollSkillClass(Authentication auth, @PathVariable Long id) {
        requireRole(auth, "STUDENT");
        return skillClasses.enrollInClass(identity(auth).userId(), id);
    }

    @PostMapping("/skill-classes/{id}/join")
    public Map<String, Object> joinSkillClass(Authentication auth, @PathVariable Long id) {
        requireRole(auth, "STUDENT");
        return skillClasses.joinClass(identity(auth).userId(), id);
    }

    @PatchMapping("/skill-classes/{id}/complete")
    public Map<String, Object> completeSkillClass(Authentication auth, @PathVariable Long id) {
        requireRole(auth, "STUDENT");
        return skillClasses.completeClass(identity(auth).userId(), id);
    }

    @GetMapping("/internships")
    public List<Map<String, Object>> internships(Authentication auth) {
        identity(auth);
        return portal.listInternships(identity(auth).userId());
    }

    @PostMapping("/internships")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addInternship(Authentication auth, @Valid @RequestBody InternshipRequest request) {
        requireRole(auth, "COMPANY");
        Map<String, Object> created = new LinkedHashMap<>(portal.addInternship(identity(auth).userId(), request));
        Long id = ((Number) created.get("id")).longValue();
        int notified = internshipRepo.findById(id).map(dataMgmt::notifyEligibleForInternship).orElse(0);
        created.put("notifiedEligibleCount", notified);
        return created;
    }

    @GetMapping("/placements")
    public List<Map<String, Object>> placements(Authentication auth) {
        identity(auth);
        return portal.listPlacements(identity(auth).userId());
    }

    @PostMapping("/placements")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addPlacement(Authentication auth, @Valid @RequestBody PlacementRequest request) {
        requireRole(auth, "COMPANY");
        Map<String, Object> created = new LinkedHashMap<>(portal.addPlacement(identity(auth).userId(), request));
        Long id = ((Number) created.get("id")).longValue();
        int notified = placementRepo.findById(id).map(dataMgmt::notifyEligibleForPlacement).orElse(0);
        created.put("notifiedEligibleCount", notified);
        return created;
    }

    @GetMapping("/applications")
    public List<Map<String, Object>> applications(Authentication auth) {
        return portal.listApplications(identity(auth).userId());
    }

    @GetMapping("/applications/paged")
    public Map<String, Object> applicationsPaged(Authentication auth,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return paginate(portal.listApplications(identity(auth).userId()), page, size);
    }

    @PostMapping("/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> apply(Authentication auth, @Valid @RequestBody ApplyRequest request) {
        requireRole(auth, "STUDENT");
        return portal.apply(identity(auth).userId(), request);
    }

    @PatchMapping("/applications/{id}")
    public Map<String, Object> updateApplication(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {
        requireRole(auth, "COMPANY");
        return portal.updateApplication(identity(auth).userId(), id, request);
    }

    @GetMapping("/notifications")
    public List<Map<String, Object>> notifications(Authentication auth) {
        JwtService.Identity current = identity(auth);
        return portal.listNotifications(current.userId());
    }

    @GetMapping(value = "/notifications/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter notificationStream(Authentication auth) {
        return notificationStream.subscribe(identity(auth).userId());
    }

    @PatchMapping("/notifications/{id}/read")
    public Map<String, Object> markNotificationRead(Authentication auth, @PathVariable Long id) {
        return portal.markNotificationRead(identity(auth).userId(), id);
    }

    @PostMapping("/notifications/read-all")
    public Map<String, Object> markAllNotificationsRead(Authentication auth) {
        return portal.markAllNotificationsRead(identity(auth).userId());
    }

    @GetMapping("/skills/recommendations")
    public Map<String, Object> skillRecommendations(Authentication auth) {
        requireRole(auth, "STUDENT");
        return career.skillRecommendations(identity(auth).userId());
    }

    @PostMapping("/resume/analyze")
    public Map<String, Object> analyzeResume(Authentication auth, @Valid @RequestBody ResumeAnalyzeRequest request) {
        requireRole(auth, "STUDENT");
        return career.analyzeResume(identity(auth).userId(), request);
    }

    @GetMapping("/resume/latest")
    public Map<String, Object> latestResume(Authentication auth) {
        requireRole(auth, "STUDENT");
        return career.latestResumeAnalysis(identity(auth).userId());
    }

    @GetMapping("/assessments/skill-matrix")
    public Map<String, Object> skillMatrix(Authentication auth) {
        requireRole(auth, "STUDENT");
        return career.skillAssessmentMatrix(identity(auth).userId());
    }

    @PostMapping("/assessments/skill-verify")
    public Map<String, Object> verifySkill(Authentication auth, @Valid @RequestBody SkillVerifyRequest request) {
        requireRole(auth, "STUDENT");
        return career.verifySkill(identity(auth).userId(), request);
    }

    @GetMapping("/external-jobs")
    public Map<String, Object> externalJobs(Authentication auth,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String q) {
        requireRole(auth, "STUDENT");
        return career.listExternalJobs(identity(auth).userId(), source, type, q);
    }

    @PostMapping("/external-jobs/track")
    public Map<String, Object> trackExternalJob(Authentication auth, @Valid @RequestBody TrackExternalJobRequest request) {
        requireRole(auth, "STUDENT");
        return career.trackExternalJob(identity(auth).userId(), request);
    }

    @GetMapping("/external-jobs/tracked")
    public List<Map<String, Object>> trackedExternalJobs(Authentication auth) {
        requireRole(auth, "STUDENT");
        return career.listTrackedExternalJobs(identity(auth).userId());
    }

    @GetMapping("/assessments")
    public Map<String, Object> assessments(Authentication auth) {
        identity(auth);
        return career.listAssessments(identity(auth).userId());
    }

    @PostMapping("/assessments/{key}/submit")
    public Map<String, Object> submitAssessment(Authentication auth, @PathVariable String key,
            @Valid @RequestBody AssessmentSubmitRequest request) {
        requireRole(auth, "STUDENT");
        return career.submitAssessment(identity(auth).userId(), key, request);
    }

    @GetMapping("/assessments/attempts")
    public List<Map<String, Object>> assessmentAttempts(Authentication auth) {
        return career.listAttempts(identity(auth).userId());
    }

    @GetMapping("/analytics/placement")
    public Map<String, Object> placementAnalytics(Authentication auth) {
        return career.placementAnalytics(identity(auth).userId());
    }

    @GetMapping("/analytics/public-overview")
    public Map<String, Object> publicOverview() {
        return career.publicOverview();
    }

    // ---------- College Admin Portal Endpoints ----------
    @GetMapping("/faculty")
    public List<Map<String, Object>> faculty(Authentication auth) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.listFaculty(identity(auth).userId());
    }

    @PostMapping("/faculty")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addFaculty(Authentication auth, @Valid @RequestBody FacultyRequest request) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.addFaculty(identity(auth).userId(), request);
    }

    @PatchMapping("/students/{id}/verify")
    public Map<String, Object> verifyStudent(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody VerificationRequest request) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.verifyStudent(identity(auth).userId(), id, request);
    }

    @PostMapping("/attendance")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> recordAttendance(Authentication auth, @Valid @RequestBody AttendanceUpdateRequest request) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.recordAttendance(identity(auth).userId(), request);
    }

    @GetMapping("/mentoring")
    public List<Map<String, Object>> mentoringRecords(Authentication auth) {
        requireOneOf(auth, "COLLEGE", "STUDENT");
        return dataMgmt.listMentoringRecords(identity(auth).userId());
    }

    @PostMapping("/mentoring")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addMentoringRecord(Authentication auth, @Valid @RequestBody MentoringRequest request) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.addMentoringRecord(identity(auth).userId(), request);
    }

    @GetMapping("/leaves")
    public List<Map<String, Object>> leaveRequests(Authentication auth) {
        requireOneOf(auth, "COLLEGE", "STUDENT");
        return dataMgmt.listLeaveRequests(identity(auth).userId());
    }

    @PostMapping("/student/leaves")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> submitLeave(Authentication auth, @Valid @RequestBody LeaveSubmitRequest request) {
        requireRole(auth, "STUDENT");
        return dataMgmt.submitLeaveRequest(identity(auth).userId(), request);
    }

    @PatchMapping("/leaves/{id}")
    public Map<String, Object> decideLeave(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody LeaveDecisionRequest request) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.decideLeaveRequest(identity(auth).userId(), id, request);
    }

    @GetMapping("/colleges/rankings")
    public List<Map<String, Object>> collegeRankings(Authentication auth) {
        identity(auth);
        return dataMgmt.collegeRankings();
    }

    // ---------- Student 360 Portfolio Endpoints ----------
    @GetMapping("/student/portfolio")
    public Map<String, Object> studentPortfolio(Authentication auth) {
        requireRole(auth, "STUDENT");
        return dataMgmt.studentPortfolio(identity(auth).userId());
    }

    @PostMapping("/student/academics")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> upsertAcademics(Authentication auth, @Valid @RequestBody AcademicRecordRequest request) {
        requireRole(auth, "STUDENT");
        return dataMgmt.upsertAcademicRecord(identity(auth).userId(), request);
    }

    @PostMapping("/student/projects")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addProject(Authentication auth, @Valid @RequestBody ProjectRequest request) {
        requireRole(auth, "STUDENT");
        return dataMgmt.addProject(identity(auth).userId(), request);
    }

    @PostMapping("/student/certifications")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addCertification(Authentication auth, @Valid @RequestBody CertificationRequest request) {
        requireRole(auth, "STUDENT");
        return dataMgmt.addCertification(identity(auth).userId(), request);
    }

    @PostMapping("/student/achievements")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addAchievement(Authentication auth, @Valid @RequestBody AchievementRequest request) {
        requireRole(auth, "STUDENT");
        return dataMgmt.addAchievement(identity(auth).userId(), request);
    }

    // ---------- Company Eligibility & Interviews ----------
    @GetMapping("/company/eligible-students")
    public Map<String, Object> eligibleStudents(Authentication auth,
            @RequestParam String opportunityType, @RequestParam Long opportunityId) {
        requireRole(auth, "COMPANY");
        return dataMgmt.eligibleStudentsForOpportunity(identity(auth).userId(), opportunityType, opportunityId);
    }

    @GetMapping("/interviews")
    public List<Map<String, Object>> interviews(Authentication auth) {
        return dataMgmt.listInterviews(identity(auth).userId());
    }

    @PostMapping("/interviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> scheduleInterview(Authentication auth, @Valid @RequestBody InterviewRequest request) {
        requireRole(auth, "COMPANY");
        return dataMgmt.scheduleInterview(identity(auth).userId(), request);
    }

    @PatchMapping("/interviews/{id}")
    public Map<String, Object> updateInterview(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody InterviewUpdateRequest request) {
        requireRole(auth, "COMPANY");
        return dataMgmt.updateInterview(identity(auth).userId(), id, request);
    }

    // ---------- Automated Data Management: Bulk Import, ERP & Demo Cleanup ----------
    @PostMapping("/imports/students")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> importStudents(Authentication auth, @Valid @RequestBody BulkImportRequest request) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.importStudents(identity(auth).userId(), request);
    }

    @GetMapping("/imports/logs")
    public List<Map<String, Object>> importLogs(Authentication auth) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.listImportLogs(identity(auth).userId());
    }

    @GetMapping("/integrations/erp")
    public List<Map<String, Object>> erpStatus(Authentication auth) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.listErpIntegrations(identity(auth).userId());
    }

    @PostMapping("/integrations/erp")
    public Map<String, Object> configureErp(Authentication auth, @Valid @RequestBody ErpConfigRequest request) {
        requireRole(auth, "COLLEGE");
        return dataMgmt.configureAndSyncErp(identity(auth).userId(), request);
    }

    @DeleteMapping("/admin/demo-data")
    public Map<String, Object> removeDemoData(Authentication auth) {
        requireOneOf(auth, "COLLEGE", "ADMIN");
        return dataMgmt.removeDemoData(identity(auth).userId());
    }

    // ---------- Platform Admin Dashboard Endpoints ----------
    @GetMapping("/admin/overview")
    public Map<String, Object> adminOverview(Authentication auth) {
        requireRole(auth, "ADMIN");
        return admin.overview();
    }

    @GetMapping("/admin/users")
    public Map<String, Object> adminUsers(Authentication auth, @RequestParam(required = false) String role,
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        requireRole(auth, "ADMIN");
        return paginate(admin.listUsers(role, q), page, size);
    }

    @GetMapping("/admin/colleges")
    public List<Map<String, Object>> adminColleges(Authentication auth) {
        requireRole(auth, "ADMIN");
        return admin.listCollegesSummary();
    }

    @GetMapping("/admin/companies")
    public List<Map<String, Object>> adminCompanies(Authentication auth) {
        requireRole(auth, "ADMIN");
        return admin.listCompaniesSummary();
    }

    @GetMapping("/admin/students")
    public Map<String, Object> adminStudents(Authentication auth, @RequestParam(required = false) String q,
            @RequestParam(required = false) String status, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        requireRole(auth, "ADMIN");
        return paginate(admin.listStudentsForAdmin(q, status), page, size);
    }

    @PatchMapping("/admin/students/{id}/verification")
    public Map<String, Object> adminVerifyStudent(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody VerificationRequest request) {
        requireRole(auth, "ADMIN");
        return admin.updateStudentVerification(id, request);
    }

    @GetMapping("/admin/opportunities")
    public Map<String, Object> adminOpportunities(Authentication auth) {
        requireRole(auth, "ADMIN");
        return admin.listAllOpportunities();
    }

    @PostMapping("/admin/notifications/broadcast")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> adminBroadcast(Authentication auth,
            @Valid @RequestBody BroadcastNotificationRequest request) {
        requireRole(auth, "ADMIN");
        return admin.broadcastNotification(request);
    }

    private static Map<String, Object> paginate(List<Map<String, Object>> items, int page, int size) {
        int safeSize = Math.max(1, Math.min(50, size));
        int safePage = Math.max(0, page);
        int totalItems = items.size();
        int totalPages = Math.max(1, (int) Math.ceil(totalItems * 1.0 / safeSize));
        int from = Math.min(totalItems, safePage * safeSize);
        int to = Math.min(totalItems, from + safeSize);
        return Map.of("items", items.subList(from, to), "page", safePage, "size", safeSize,
                "totalItems", totalItems, "totalPages", totalPages);
    }

    @GetMapping("/colleges")
    public List<Map<String, Object>> colleges(Authentication auth) {
        identity(auth);
        return portal.listColleges();
    }

    @GetMapping("/companies")
    public List<Map<String, Object>> companies(Authentication auth) {
        identity(auth);
        return portal.listCompanies();
    }

    @GetMapping("/company/opportunities")
    public Map<String, Object> companyOpportunities(Authentication auth) {
        requireRole(auth, "COMPANY");
        return portal.companyOpportunities(identity(auth).userId());
    }

    private static JwtService.Identity identity(Authentication auth) {
        if (auth == null || !(auth.getPrincipal() instanceof JwtService.Identity current))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue");
        return current;
    }
    private static void requireRole(Authentication auth, String role) {
        if (!identity(auth).role().equals(role))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This action is not available for your account type");
    }
    private static void requireOneOf(Authentication auth, String first, String second) {
        String role = identity(auth).role();
        if (!role.equals(first) && !role.equals(second))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This action is not available for your account type");
    }
}
