package com.portal.service;

import com.portal.dto.InnovationDtos.*;
import com.portal.entity.*;
import com.portal.repository.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CollaborationService {
    private final UserRepository users;
    private final StudentRepository students;
    private final CollegeRepository colleges;
    private final CompanyRepository companies;
    private final StudentSkillRepository studentSkills;
    private final CompanyRequiredSkillRepository requiredSkills;
    private final SkillProofRepository skillProofs;
    private final ProjectRepository projects;
    private final CertificationRepository certifications;
    private final AchievementRepository achievements;
    private final AssessmentAttemptRepository assessments;
    private final MentoringRecordRepository mentoringRecords;
    private final ApplicationRepository applications;
    private final InternshipRepository internships;
    private final PlacementRepository placements;
    private final IndustryChallengeRepository challenges;
    private final ChallengeSubmissionRepository challengeSubmissions;
    private final InternshipMilestoneRepository milestones;
    private final ReverseMentoringSessionRepository reverseSessions;
    private final MarketplaceProposalRepository proposals;
    private final MarketplaceRequestRepository marketRequests;
    private final PortalService portalService;

    public CollaborationService(UserRepository users, StudentRepository students, CollegeRepository colleges,
            CompanyRepository companies, StudentSkillRepository studentSkills,
            CompanyRequiredSkillRepository requiredSkills, SkillProofRepository skillProofs,
            ProjectRepository projects, CertificationRepository certifications, AchievementRepository achievements,
            AssessmentAttemptRepository assessments, MentoringRecordRepository mentoringRecords,
            ApplicationRepository applications, InternshipRepository internships, PlacementRepository placements,
            IndustryChallengeRepository challenges, ChallengeSubmissionRepository challengeSubmissions,
            InternshipMilestoneRepository milestones, ReverseMentoringSessionRepository reverseSessions,
            MarketplaceProposalRepository proposals, MarketplaceRequestRepository marketRequests,
            PortalService portalService) {
        this.users = users;
        this.students = students;
        this.colleges = colleges;
        this.companies = companies;
        this.studentSkills = studentSkills;
        this.requiredSkills = requiredSkills;
        this.skillProofs = skillProofs;
        this.projects = projects;
        this.certifications = certifications;
        this.achievements = achievements;
        this.assessments = assessments;
        this.mentoringRecords = mentoringRecords;
        this.applications = applications;
        this.internships = internships;
        this.placements = placements;
        this.challenges = challenges;
        this.challengeSubmissions = challengeSubmissions;
        this.milestones = milestones;
        this.reverseSessions = reverseSessions;
        this.proposals = proposals;
        this.marketRequests = marketRequests;
        this.portalService = portalService;
    }

    // 9. LIFETIME SKILL PASSPORT
    @Transactional
    public Map<String, Object> lifetimePassport(Long studentUserId) {
        Student student = studentFor(studentUserId);
        if (student.passportToken == null || student.passportToken.isBlank()) {
            student.passportToken = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
            students.save(student);
        }
        return buildPassport(student);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> publicPassport(String token) {
        Student student = students.findByPassportToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill passport link not found"));
        return buildPassport(student);
    }

    private Map<String, Object> buildPassport(Student s) {
        List<SkillProof> proofs = skillProofs.findByStudent_IdOrderBySubmittedAtDesc(s.id);
        Set<String> verifiedSkillNames = proofs.stream()
                .filter(p -> "VERIFIED".equalsIgnoreCase(p.status))
                .map(p -> p.skillName).collect(Collectors.toCollection(LinkedHashSet::new));
        List<String> allSkills = studentSkills.findByStudent_Id(s.id).stream().map(ss -> ss.skill.name).toList();
        List<Map<String, Object>> projs = projects.findByStudent_IdOrderByCompletedOnDesc(s.id).stream()
                .map(p -> map("title", p.title, "technologies", p.technologies, "summary", p.summary, "completedOn", p.completedOn)).toList();
        List<Map<String, Object>> certs = certifications.findByStudent_IdOrderByIssuedOnDesc(s.id).stream()
                .map(c -> map("title", c.title, "issuer", c.issuer, "issuedOn", c.issuedOn)).toList();
        List<Map<String, Object>> achs = achievements.findByStudent_IdOrderByAchievedOnDesc(s.id).stream()
                .map(a -> map("title", a.title, "category", a.category, "organization", a.organization, "scoreOrRank", a.scoreOrRank)).toList();
        List<Map<String, Object>> assess = assessments.findByStudent_IdOrderByCompletedAtDesc(s.id).stream()
                .map(a -> map("title", a.title, "category", a.category, "percentage", a.percentage, "passed", a.passed, "completedAt", a.completedAt)).toList();
        List<Map<String, Object>> mentors = mentoringRecords.findByStudent_IdOrderBySessionDateDesc(s.id).stream()
                .map(m -> map("mentorName", m.mentorName, "notes", m.notes, "sessionDate", m.sessionDate)).toList();
        List<Map<String, Object>> internTrack = milestones.findByStudent_IdOrderByWeekNumberAsc(s.id).stream()
                .map(this::milestoneView).toList();

        return map(
                "passportToken", s.passportToken,
                "student", map("fullName", s.fullName, "rollNumber", s.rollNumber, "collegeName", s.collegeName,
                        "branch", s.branch, "yearOfStudy", s.yearOfStudy, "cgpa", s.cgpa,
                        "verificationStatus", s.verificationStatus, "placementStatus", s.placementStatus),
                "verifiedSkills", verifiedSkillNames,
                "allSkills", allSkills,
                "projects", projs,
                "certifications", certs,
                "achievements", achs,
                "assessments", assess,
                "mentorFeedback", mentors,
                "internshipMilestones", internTrack
        );
    }

    // 11. INTERNSHIP REALITY TRACKER
    @Transactional
    public Map<String, Object> submitMilestone(Long studentUserId, MilestoneSubmitRequest request) {
        Student student = studentFor(studentUserId);
        Application app = applications.findById(request.applicationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        if (!app.student.id.equals(student.id) || !"INTERNSHIP".equalsIgnoreCase(app.opportunityType)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Select your own internship application");
        }
        Internship intern = internships.findById(app.opportunityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Internship not found"));

        InternshipMilestone m = new InternshipMilestone();
        m.student = student;
        m.company = intern.company;
        m.applicationId = app.id;
        m.weekNumber = request.weekNumber();
        m.title = request.title().trim();
        m.reportText = request.reportText().trim();
        m.artifactUrl = request.artifactUrl();
        m.status = "SUBMITTED";
        InternshipMilestone saved = milestones.save(m);

        portalService.pushNotification(intern.company.user,
                student.fullName + " submitted Week " + saved.weekNumber + " milestone: " + saved.title);
        return milestoneView(saved);
    }

    @Transactional
    public Map<String, Object> assignMilestone(Long companyUserId, MilestoneAssignRequest request) {
        Company company = companyFor(companyUserId);
        Student student = students.findById(request.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        InternshipMilestone m = new InternshipMilestone();
        m.student = student;
        m.company = company;
        m.applicationId = request.applicationId();
        m.weekNumber = request.weekNumber();
        m.title = request.title().trim();
        m.mentorTask = request.mentorTask().trim();
        m.status = "ASSIGNED";
        InternshipMilestone saved = milestones.save(m);

        portalService.pushNotification(student.user,
                company.companyName + " assigned Week " + saved.weekNumber + " internship task: " + saved.title);
        return milestoneView(saved);
    }

    @Transactional
    public Map<String, Object> reviewMilestone(Long companyUserId, Long milestoneId, MilestoneReviewRequest request) {
        Company company = companyFor(companyUserId);
        InternshipMilestone m = milestones.findById(milestoneId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Milestone not found"));
        if (m.company != null && !m.company.id.equals(company.id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your company milestone");
        }
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("APPROVED", "REVISION_NEEDED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be APPROVED or REVISION_NEEDED");
        }
        m.status = status;
        m.mentorRating = request.rating();
        m.mentorFeedback = request.feedback();
        m.updatedAt = Instant.now();
        InternshipMilestone saved = milestones.save(m);

        portalService.pushNotification(m.student.user,
                "Internship Week " + saved.weekNumber + " milestone '" + saved.title + "' was marked " + status.toLowerCase(Locale.ROOT) + ".");
        return milestoneView(saved);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listMilestonesAndReport(Long userId) {
        User u = user(userId);
        List<InternshipMilestone> list = switch (u.role) {
            case "STUDENT" -> milestones.findByStudent_IdOrderByWeekNumberAsc(studentFor(userId).id);
            case "COMPANY" -> milestones.findByCompany_IdOrderByUpdatedAtDesc(companyFor(userId).id);
            default -> milestones.findAllByOrderByUpdatedAtDesc();
        };
        long approved = list.stream().filter(m -> "APPROVED".equalsIgnoreCase(m.status)).count();
        double avgRating = list.stream().map(m -> m.mentorRating).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).average().orElse(0.0);
        int completionPct = list.isEmpty() ? 0 : (int) Math.round(approved * 100.0 / list.size());
        return map("milestones", list.stream().map(this::milestoneView).toList(),
                "summary", map("total", list.size(), "approved", approved,
                        "completionPercentage", completionPct, "averageRating", Math.round(avgRating * 10.0) / 10.0));
    }

    // 14. REVERSE MENTORSHIP
    @Transactional
    public Map<String, Object> scheduleReverseMentoring(Long userId, ReverseMentoringRequest request) {
        User u = user(userId);
        String dir = request.direction().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("STUDENT_DEMO", "INDUSTRY_MENTOR").contains(dir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Direction must be STUDENT_DEMO or INDUSTRY_MENTOR");
        }
        String hostName = switch (u.role) {
            case "STUDENT" -> studentFor(userId).fullName;
            case "COMPANY" -> companyFor(userId).companyName;
            case "COLLEGE" -> colleges.findByUser_Id(userId).map(c -> c.collegeName).orElse("College");
            default -> u.email;
        };
        ReverseMentoringSession s = new ReverseMentoringSession();
        s.hostUser = u;
        s.hostName = hostName;
        s.direction = dir;
        s.topic = request.topic().trim();
        s.scheduledAt = request.scheduledAt();
        s.notes = request.notes();
        return reverseSessionView(reverseSessions.save(s));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listReverseMentoring() {
        return reverseSessions.findAllByOrderByScheduledAtAsc().stream()
                .map(this::reverseSessionView).toList();
    }

    @Transactional
    public Map<String, Object> completeReverseMentoring(Long userId, Long sessionId, ReverseMentoringFeedbackRequest request) {
        user(userId);
        ReverseMentoringSession s = reverseSessions.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
        s.status = "COMPLETED";
        s.feedback = request.feedback();
        ReverseMentoringSession saved = reverseSessions.save(s);
        portalService.pushNotification(s.hostUser, "Reverse mentorship feedback added for '" + s.topic + "'.");
        return reverseSessionView(saved);
    }

    // 15. COLLEGE-COMPANY COLLABORATION MARKETPLACE
    @Transactional
    public Map<String, Object> createProposal(Long collegeUserId, MarketplaceProposalRequest request) {
        College college = collegeFor(collegeUserId);
        String type = request.proposalType().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PROJECT", "RESEARCH", "INNOVATION", "EXPERTISE").contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type must be PROJECT, RESEARCH, INNOVATION, or EXPERTISE");
        }
        MarketplaceProposal p = new MarketplaceProposal();
        p.college = college;
        p.proposalType = type;
        p.title = request.title().trim();
        p.domain = request.domain().trim();
        p.summary = request.summary().trim();
        p.requiredSupport = request.requiredSupport();
        return proposalView(proposals.save(p));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listMarketplace(Long userId) {
        User u = user(userId);
        List<Map<String, Object>> propViews = proposals.findAllByOrderByCreatedAtDesc().stream()
                .map(this::proposalView).toList();
        List<Map<String, Object>> reqViews = switch (u.role) {
            case "COMPANY" -> marketRequests.findByCompany_IdOrderByCreatedAtDesc(companyFor(userId).id).stream()
                    .map(this::marketRequestView).toList();
            case "COLLEGE" -> {
                Long colId = collegeFor(userId).id;
                yield marketRequests.findAll().stream()
                        .filter(r -> r.proposal.college.id.equals(colId))
                        .map(this::marketRequestView).toList();
            }
            default -> List.of();
        };
        return map("proposals", propViews, "requests", reqViews);
    }

    @Transactional
    public Map<String, Object> requestCollaboration(Long companyUserId, MarketplaceCollabRequest request) {
        Company company = companyFor(companyUserId);
        MarketplaceProposal prop = proposals.findById(request.proposalId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proposal not found"));
        String reqType = request.requestType().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("SPONSOR", "COLLABORATE", "MENTOR", "INTERNSHIP_OFFER").contains(reqType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid collaboration request type");
        }
        MarketplaceRequest mr = new MarketplaceRequest();
        mr.proposal = prop;
        mr.company = company;
        mr.requestType = reqType;
        mr.message = request.message().trim();
        MarketplaceRequest saved = marketRequests.save(mr);

        portalService.pushNotification(prop.college.user,
                company.companyName + " sent a " + reqType.toLowerCase(Locale.ROOT) + " request for '" + prop.title + "'.");
        return marketRequestView(saved);
    }

    @Transactional
    public Map<String, Object> decideCollaboration(Long collegeUserId, Long requestId, MarketplaceDecisionRequest request) {
        College college = collegeFor(collegeUserId);
        MarketplaceRequest mr = marketRequests.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collaboration request not found"));
        if (!mr.proposal.college.id.equals(college.id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your college proposal");
        }
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("APPROVED", "DECLINED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be APPROVED or DECLINED");
        }
        mr.status = status;
        MarketplaceRequest saved = marketRequests.save(mr);
        portalService.pushNotification(mr.company.user,
                college.collegeName + " " + status.toLowerCase(Locale.ROOT) + " your collaboration request for '" + mr.proposal.title + "'.");
        return marketRequestView(saved);
    }

    // 10. SMART CURRICULUM ALERT & 12. FUTURE SKILL DEMAND PREDICTOR
    @Transactional(readOnly = true)
    public Map<String, Object> curriculumAndDemandInsights(Long userId) {
        User u = user(userId);
        List<Student> scopedStudents = "COLLEGE".equals(u.role)
                ? students.findByCollegeNameContainingIgnoreCase(collegeFor(userId).collegeName)
                : students.findAll();

        Map<String, Integer> demand = new LinkedHashMap<>();
        requiredSkills.findAll().forEach(rs -> demand.merge(norm(rs.skill.name), 2, Integer::sum));
        placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now()).forEach(p -> {
            for (String s : p.requiredSkills.split(",")) if (!s.isBlank()) demand.merge(norm(s), 1, Integer::sum);
        });
        internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now()).forEach(i -> {
            for (String s : i.requiredSkills.split(",")) if (!s.isBlank()) demand.merge(norm(s), 1, Integer::sum);
        });
        challenges.findAll().forEach(ch -> {
            for (String s : ch.requiredSkills.split(",")) if (!s.isBlank()) demand.merge(norm(s), 1, Integer::sum);
        });

        Map<String, Long> studentSupply = new HashMap<>();
        Map<String, Set<String>> deptSkillMap = new LinkedHashMap<>();
        Map<String, Integer> deptCounts = new LinkedHashMap<>();

        for (Student s : scopedStudents) {
            String branch = s.branch == null ? "Other" : s.branch;
            deptCounts.merge(branch, 1, Integer::sum);
            Set<String> owned = studentSkills.findByStudent_Id(s.id).stream()
                    .map(ss -> norm(ss.skill.name)).collect(Collectors.toSet());
            owned.forEach(sk -> studentSupply.merge(sk, 1L, Long::sum));
            deptSkillMap.computeIfAbsent(branch, k -> new HashSet<>()).addAll(owned);
        }

        int totalStudents = Math.max(1, scopedStudents.size());
        List<Map<String, Object>> demanded = demand.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .map(e -> {
                    long have = studentSupply.getOrDefault(e.getKey(), 0L);
                    int coverage = (int) Math.round(have * 100.0 / totalStudents);
                    int gap = Math.max(0, 100 - coverage);
                    String action = gap >= 60 ? "Urgent workshop / curriculum elective recommended"
                            : gap >= 30 ? "Add hands-on lab module" : "Healthy coverage";
                    return map("skill", pretty(e.getKey()), "demandWeight", e.getValue(),
                            "coveragePercent", coverage, "gapPercent", gap,
                            "estimatedTrend", e.getValue() >= 3 ? "High Growth (Estimate)" : "Steady Demand (Estimate)",
                            "trainingSuggestion", action);
                }).toList();

        List<Map<String, Object>> departmentGaps = new ArrayList<>();
        Set<String> topDemanded = demand.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5).map(Map.Entry::getKey).collect(Collectors.toCollection(LinkedHashSet::new));
        for (var entry : deptCounts.entrySet()) {
            Set<String> deptSkills = deptSkillMap.getOrDefault(entry.getKey(), Set.of());
            List<String> missingInDept = topDemanded.stream()
                    .filter(sk -> !deptSkills.contains(sk)).map(CollaborationService::pretty).toList();
            departmentGaps.add(map("department", entry.getKey(), "students", entry.getValue(),
                    "missingTopSkills", missingInDept,
                    "curriculumAlert", missingInDept.isEmpty()
                            ? "Aligned with top industry requirements"
                            : "Introduce practical labs for: " + String.join(", ", missingInDept)));
        }

        return map(
                "estimateLabel", "Portal-data estimates (based on current MySQL company requirements, vacancies & challenges)",
                "mostDemandedSkills", demanded,
                "departmentGaps", departmentGaps,
                "verifiedSkillsTotal", skillProofs.countByStatus("VERIFIED"),
                "challengeSubmissionsTotal", challengeSubmissions.count(),
                "challengeShortlistedTotal", challengeSubmissions.countByStatusIn(List.of("SHORTLISTED", "WINNER"))
        );
    }

    // 13. SKILL REFRESH ALERTS
    @Transactional
    public Map<String, Object> checkSkillRefreshAlerts(Long studentUserId) {
        Student student = studentFor(studentUserId);
        List<StudentSkill> owned = studentSkills.findByStudent_Id(student.id);
        List<AssessmentAttempt> attempts = assessments.findByStudent_IdOrderByCompletedAtDesc(student.id);
        Set<String> verifiedProofs = skillProofs.findByStudent_IdOrderBySubmittedAtDesc(student.id).stream()
                .filter(p -> "VERIFIED".equalsIgnoreCase(p.status))
                .map(p -> norm(p.skillName)).collect(Collectors.toSet());
        List<Project> projList = projects.findByStudent_IdOrderByCompletedOnDesc(student.id);

        List<String> alerts = new ArrayList<>();
        if (attempts.isEmpty()) {
            alerts.add("Skill assessment refresh needed: Take an online Aptitude or DSA Coding assessment to benchmark your readiness.");
        }
        List<String> unverified = owned.stream()
                .map(ss -> ss.skill.name)
                .filter(n -> !verifiedProofs.contains(norm(n)))
                .limit(3).toList();
        if (!unverified.isEmpty()) {
            alerts.add("Proof update recommended: Submit project/GitHub evidence for " + String.join(", ", unverified) + ".");
        }
        if (projList.isEmpty()) {
            alerts.add("Project portfolio alert: Add at least 1 documented project so recruiters see applied skill proof.");
        }
        Set<String> ownedNorm = owned.stream().map(ss -> norm(ss.skill.name)).collect(Collectors.toSet());
        List<String> newIndustryReqs = requiredSkills.findAll().stream()
                .map(rs -> rs.skill.name)
                .filter(n -> !ownedNorm.contains(norm(n)))
                .distinct().limit(3).toList();
        if (!newIndustryReqs.isEmpty()) {
            alerts.add("New industry requirement alert: Employers are actively seeking " + String.join(", ", newIndustryReqs) + ".");
        }

        for (String msg : alerts) {
            portalService.pushNotification(student.user, msg);
        }
        return map("alertsGenerated", alerts.size(), "alerts", alerts);
    }

    private Map<String, Object> milestoneView(InternshipMilestone m) {
        return map("id", m.id, "studentId", m.student.id, "studentName", m.student.fullName,
                "companyName", m.company == null ? "Company" : m.company.companyName,
                "applicationId", m.applicationId, "weekNumber", m.weekNumber, "title", m.title,
                "mentorTask", m.mentorTask, "reportText", m.reportText, "artifactUrl", m.artifactUrl,
                "status", m.status, "mentorRating", m.mentorRating, "mentorFeedback", m.mentorFeedback,
                "updatedAt", m.updatedAt);
    }

    private Map<String, Object> reverseSessionView(ReverseMentoringSession s) {
        return map("id", s.id, "hostName", s.hostName, "direction", s.direction, "topic", s.topic,
                "scheduledAt", s.scheduledAt, "notes", s.notes, "status", s.status, "feedback", s.feedback);
    }

    private Map<String, Object> proposalView(MarketplaceProposal p) {
        return map("id", p.id, "collegeName", p.college.collegeName, "proposalType", p.proposalType,
                "title", p.title, "domain", p.domain, "summary", p.summary,
                "requiredSupport", p.requiredSupport, "status", p.status, "createdAt", p.createdAt);
    }

    private Map<String, Object> marketRequestView(MarketplaceRequest r) {
        return map("id", r.id, "proposalId", r.proposal.id, "proposalTitle", r.proposal.title,
                "collegeName", r.proposal.college.collegeName, "companyName", r.company.companyName,
                "requestType", r.requestType, "message", r.message, "status", r.status, "createdAt", r.createdAt);
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

    private Student studentFor(Long id) {
        return students.findByUser_Id(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
    }

    private College collegeFor(Long id) {
        return colleges.findByUser_Id(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "College not found"));
    }

    private Company companyFor(Long id) {
        return companies.findByUser_Id(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private static String pretty(String s) {
        if (s == null || s.isBlank()) return "";
        return Arrays.stream(s.trim().split("\\s+"))
                .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1))
                .collect(Collectors.joining(" "));
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }
}
