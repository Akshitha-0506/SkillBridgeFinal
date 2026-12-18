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
public class SkillIntelligenceService {
    private final UserRepository users;
    private final StudentRepository students;
    private final CollegeRepository colleges;
    private final CompanyRepository companies;
    private final StudentSkillRepository studentSkills;
    private final CompanyRequiredSkillRepository requiredSkills;
    private final AssessmentAttemptRepository assessments;
    private final ProjectRepository projects;
    private final CertificationRepository certifications;
    private final PlacementRepository placements;
    private final InternshipRepository internships;
    private final SkillProofRepository skillProofs;
    private final SkillRepairPlanRepository repairPlans;
    private final PortalService portalService;

    public SkillIntelligenceService(UserRepository users, StudentRepository students,
            CollegeRepository colleges, CompanyRepository companies,
            StudentSkillRepository studentSkills, CompanyRequiredSkillRepository requiredSkills,
            AssessmentAttemptRepository assessments, ProjectRepository projects,
            CertificationRepository certifications, PlacementRepository placements,
            InternshipRepository internships, SkillProofRepository skillProofs,
            SkillRepairPlanRepository repairPlans, PortalService portalService) {
        this.users = users;
        this.students = students;
        this.colleges = colleges;
        this.companies = companies;
        this.studentSkills = studentSkills;
        this.requiredSkills = requiredSkills;
        this.assessments = assessments;
        this.projects = projects;
        this.certifications = certifications;
        this.placements = placements;
        this.internships = internships;
        this.skillProofs = skillProofs;
        this.repairPlans = repairPlans;
        this.portalService = portalService;
    }

    // 1. AI SKILL DNA
    @Transactional(readOnly = true)
    public Map<String, Object> skillDna(Long userId) {
        Student student = studentFor(userId);
        List<StudentSkill> owned = studentSkills.findByStudent_Id(student.id);
        List<AssessmentAttempt> attempts = assessments.findByStudent_IdOrderByCompletedAtDesc(student.id);
        List<Project> projectList = projects.findByStudent_IdOrderByCompletedOnDesc(student.id);
        List<Certification> certList = certifications.findByStudent_IdOrderByIssuedOnDesc(student.id);
        List<SkillProof> proofs = skillProofs.findByStudent_IdOrderBySubmittedAtDesc(student.id);

        Set<String> verifiedProofSkills = proofs.stream()
                .filter(p -> "VERIFIED".equalsIgnoreCase(p.status))
                .map(p -> norm(p.skillName))
                .collect(Collectors.toSet());
        Set<String> projectTechs = projectList.stream()
                .flatMap(p -> Arrays.stream((p.technologies == null ? "" : p.technologies).split(",")))
                .map(SkillIntelligenceService::norm)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toSet());

        double avgAssessment = attempts.stream().mapToInt(a -> a.percentage).average().orElse(0.0);
        int assessmentBoost = avgAssessment >= 75 ? 12 : avgAssessment >= 50 ? 6 : 0;

        List<Map<String, Object>> skillNodes = new ArrayList<>();
        List<String> strongSkills = new ArrayList<>();
        List<String> weakSkills = new ArrayList<>();

        for (StudentSkill ss : owned) {
            String key = norm(ss.skill.name);
            int base = switch ((ss.proficiency == null ? "INTERMEDIATE" : ss.proficiency).toUpperCase(Locale.ROOT)) {
                case "ADVANCED" -> 82;
                case "BEGINNER" -> 45;
                default -> 66;
            };
            boolean hasProject = projectTechs.contains(key);
            boolean hasVerifiedProof = verifiedProofSkills.contains(key);
            int score = Math.min(100, base + (hasProject ? 8 : 0) + (hasVerifiedProof ? 12 : 0)
                    + ("TECHNICAL".equalsIgnoreCase(ss.skill.category) ? assessmentBoost / 2 : 0));

            if (score >= 76) strongSkills.add(ss.skill.name);
            else if (score < 65) weakSkills.add(ss.skill.name);

            skillNodes.add(map("name", ss.skill.name, "category", ss.skill.category,
                    "proficiency", ss.proficiency, "score", score,
                    "verified", hasVerifiedProof, "hasProject", hasProject));
        }

        // Dynamic 6-axis DNA radar computed strictly from DB evidence
        int techScore = averageCategory(skillNodes, "TECHNICAL");
        int softScore = averageCategory(skillNodes, "SOFT");
        int assessScore = (int) Math.round(avgAssessment);
        int projectScore = Math.min(100, projectList.size() * 25 + (int) verifiedProofSkills.size() * 15);
        int certScore = Math.min(100, certList.size() * 25);
        int academicScore = student.cgpa == null ? 0 : (int) Math.min(100, Math.round(student.cgpa.doubleValue() * 10));

        List<Map<String, Object>> radarAxes = List.of(
                map("axis", "Technical", "value", techScore),
                map("axis", "Soft Skills", "value", softScore),
                map("axis", "Assessments", "value", assessScore),
                map("axis", "Projects & Proof", "value", projectScore),
                map("axis", "Certifications", "value", certScore),
                map("axis", "Academics", "value", academicScore)
        );
        int dnaScore = (int) Math.round(radarAxes.stream().mapToInt(a -> (Integer) a.get("value")).average().orElse(0));

        return map(
                "studentName", student.fullName,
                "dnaIndex", dnaScore,
                "strongSkills", strongSkills,
                "weakSkills", weakSkills,
                "verifiedProofCount", verifiedProofSkills.size(),
                "assessmentAverage", Math.round(avgAssessment),
                "projectCount", projectList.size(),
                "radarAxes", radarAxes,
                "skills", skillNodes
        );
    }

    // 3. PROOF-OF-SKILL VERIFICATION
    @Transactional
    public Map<String, Object> submitSkillProof(Long userId, SkillProofRequest request) {
        Student student = studentFor(userId);
        String type = request.proofType().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PROJECT", "GITHUB", "CERTIFICATE", "ASSIGNMENT", "DEMO").contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Proof type must be PROJECT, GITHUB, CERTIFICATE, ASSIGNMENT, or DEMO");
        }
        String url = request.evidenceUrl() == null ? "" : request.evidenceUrl().trim();
        if (!url.isEmpty() && !url.startsWith("https://") && !url.startsWith("http://")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Evidence URL must start with https:// or http://");
        }
        SkillProof proof = new SkillProof();
        proof.student = student;
        proof.skillName = request.skillName().trim();
        proof.proofType = type;
        proof.title = request.title().trim();
        proof.evidenceUrl = url.isEmpty() ? null : url;
        proof.description = request.description().trim();
        SkillProof saved = skillProofs.save(proof);
        return proofView(saved);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listSkillProofs(Long userId) {
        User u = user(userId);
        if ("STUDENT".equals(u.role)) {
            return skillProofs.findByStudent_IdOrderBySubmittedAtDesc(studentFor(userId).id)
                    .stream().map(this::proofView).toList();
        }
        if ("COLLEGE".equals(u.role)) {
            String colName = colleges.findByUser_Id(userId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "College not found"))
                    .collegeName.toLowerCase(Locale.ROOT);
            return skillProofs.findAllByOrderBySubmittedAtDesc().stream()
                    .filter(p -> p.student.collegeName.toLowerCase(Locale.ROOT).contains(colName))
                    .map(this::proofView).toList();
        }
        if ("COMPANY".equals(u.role)) {
            return skillProofs.findAllByOrderBySubmittedAtDesc().stream().map(this::proofView).toList();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unsupported role");
    }

    @Transactional
    public Map<String, Object> reviewSkillProof(Long userId, Long proofId, SkillProofReviewRequest request) {
        User reviewer = user(userId);
        if (!"COLLEGE".equals(reviewer.role) && !"COMPANY".equals(reviewer.role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only mentors, colleges, or company evaluators can review skill proofs");
        }
        SkillProof proof = skillProofs.findById(proofId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill proof not found"));
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("VERIFIED", "REJECTED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Review status must be VERIFIED or REJECTED");
        }
        String reviewerName = switch (reviewer.role) {
            case "COLLEGE" -> colleges.findByUser_Id(userId).map(c -> c.collegeName).orElse("College Mentor");
            case "COMPANY" -> companies.findByUser_Id(userId).map(c -> c.companyName).orElse("Industry Evaluator");
            default -> "Evaluator";
        };
        proof.status = status;
        proof.evaluatorName = reviewerName;
        proof.evaluatorFeedback = request.feedback() == null ? null : request.feedback().trim();
        proof.reviewedAt = Instant.now();
        SkillProof saved = skillProofs.save(proof);

        portalService.pushNotification(proof.student.user,
                "Skill proof '" + proof.title + "' (" + proof.skillName + ") was " + status.toLowerCase(Locale.ROOT) + " by " + reviewerName + ".");
        return proofView(saved);
    }

    // 6. SMART SKILL GAP REPAIR
    @Transactional
    public List<Map<String, Object>> generateAndListRepairPlans(Long userId, boolean autoGenerate) {
        Student student = studentFor(userId);
        if (autoGenerate) {
            Set<String> owned = studentSkills.findByStudent_Id(student.id).stream()
                    .map(ss -> norm(ss.skill.name)).collect(Collectors.toSet());
            List<String> targetOrder = requiredSkills.findAll().stream()
                    .map(rs -> rs.skill.name)
                    .filter(name -> !owned.contains(norm(name)))
                    .distinct().limit(3).toList();
            for (String missingSkill : targetOrder) {
                if (repairPlans.findByStudent_IdAndSkillNameIgnoreCase(student.id, missingSkill).isEmpty()) {
                    repairPlans.save(buildPlanEntity(student, missingSkill));
                }
            }
        }
        return repairPlans.findByStudent_IdOrderByCreatedAtDesc(student.id).stream()
                .map(this::repairPlanView).toList();
    }

    @Transactional
    public Map<String, Object> createRepairPlan(Long userId, RepairPlanCreateRequest request) {
        Student student = studentFor(userId);
        String skill = request.skillName().trim();
        Optional<SkillRepairPlan> existing = repairPlans.findByStudent_IdAndSkillNameIgnoreCase(student.id, skill);
        if (existing.isPresent()) return repairPlanView(existing.get());
        return repairPlanView(repairPlans.save(buildPlanEntity(student, skill)));
    }

    @Transactional
    public Map<String, Object> toggleRepairTask(Long userId, Long planId, RepairTaskToggleRequest request) {
        Student student = studentFor(userId);
        SkillRepairPlan plan = repairPlans.findById(planId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill repair plan not found"));
        if (!plan.student.id.equals(student.id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your learning plan");
        }
        if (request.reassessed() != null) {
            plan.reassessed = request.reassessed();
        }
        if (request.taskIndex() != null && request.taskIndex() >= 0 && request.taskIndex() < plan.totalTasks) {
            plan.completedMask = plan.completedMask ^ (1 << request.taskIndex());
        }
        int done = 0;
        for (int i = 0; i < plan.totalTasks; i++) {
            if ((plan.completedMask & (1 << i)) != 0) done++;
        }
        plan.progressPercent = (int) Math.round(done * 100.0 / Math.max(1, plan.totalTasks));
        SkillRepairPlan saved = repairPlans.save(plan);
        return repairPlanView(saved);
    }

    // 7. OPPORTUNITY RADAR
    @Transactional(readOnly = true)
    public Map<String, Object> opportunityRadar(Long userId, String interests, String preferredLocation) {
        Student student = studentFor(userId);
        Set<String> mine = studentSkills.findByStudent_Id(student.id).stream()
                .map(ss -> norm(ss.skill.name)).collect(Collectors.toSet());
        Set<String> interestTokens = splitNorm(interests);
        String locPref = preferredLocation == null ? "" : preferredLocation.trim().toLowerCase(Locale.ROOT);
        String studentBranch = student.branch == null ? "" : student.branch.toLowerCase(Locale.ROOT);

        List<Map<String, Object>> recommendations = new ArrayList<>();

        for (Placement p : placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now())) {
            recommendations.add(scoreOpportunity("PLACEMENT", p.id, p.title, p.company.companyName,
                    p.location, p.salaryPackage, p.deadline, p.requiredSkills, p.eligibleBranches,
                    p.minCgpa, p.maxBacklogs, p.graduationYear, student, mine, studentBranch, interestTokens, locPref));
        }
        for (Internship i : internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now())) {
            recommendations.add(scoreOpportunity("INTERNSHIP", i.id, i.title, i.company.companyName,
                    i.company.location, i.stipend == null ? i.duration : i.stipend, i.deadline, i.requiredSkills,
                    i.eligibility, i.minCgpa, null, null, student, mine, studentBranch, interestTokens, locPref));
        }

        recommendations.sort(Comparator.comparingInt((Map<String, Object> r) -> (Integer) r.get("matchPercentage")).reversed());
        return map("studentBranch", student.branch, "graduationYear", student.batch, "items", recommendations);
    }

    private Map<String, Object> scoreOpportunity(String type, Long id, String title, String companyName,
            String location, String compensation, LocalDate deadline, String reqSkillsCsv, String branchOrElig,
            java.math.BigDecimal minCgpa, Integer maxBacklogs, Integer gradYear, Student student,
            Set<String> mine, String studentBranch, Set<String> interestTokens, String locPref) {
        Set<String> reqSet = splitNorm(reqSkillsCsv);
        List<String> matchedSkills = reqSet.stream().filter(mine::contains).map(SkillIntelligenceService::pretty).toList();
        List<String> missingSkills = reqSet.stream().filter(s -> !mine.contains(s)).map(SkillIntelligenceService::pretty).toList();
        int skillScore = reqSet.isEmpty() ? 70 : (int) Math.round(matchedSkills.size() * 100.0 / reqSet.size());

        List<String> reasons = new ArrayList<>();
        if (!matchedSkills.isEmpty()) reasons.add("Matches skills: " + String.join(", ", matchedSkills));

        int bonus = 0;
        if (branchOrElig != null && !branchOrElig.isBlank()) {
            String lowerB = branchOrElig.toLowerCase(Locale.ROOT);
            if (lowerB.contains(studentBranch) || (studentBranch.contains("computer") && lowerB.contains("computer"))
                    || (studentBranch.contains("information") && lowerB.contains("it"))) {
                bonus += 10;
                reasons.add("Matches your department (" + student.branch + ")");
            }
        }
        if (minCgpa == null || (student.cgpa != null && student.cgpa.compareTo(minCgpa) >= 0)) {
            bonus += 5;
            if (minCgpa != null) reasons.add("Meets CGPA requirement (>= " + minCgpa + ")");
        } else {
            bonus -= 15;
            reasons.add("Below minimum CGPA (" + minCgpa + ")");
        }
        if (maxBacklogs != null && student.activeBacklogs != null && student.activeBacklogs > maxBacklogs) {
            bonus -= 15;
            reasons.add("Active backlogs exceed limit (" + maxBacklogs + ")");
        }
        if (gradYear != null && student.batch != null && gradYear.equals(student.batch)) {
            bonus += 5;
            reasons.add("Matches graduation batch " + gradYear);
        }
        if (!locPref.isBlank() && location != null && location.toLowerCase(Locale.ROOT).contains(locPref)) {
            bonus += 10;
            reasons.add("Matches preferred location (" + location + ")");
        }
        if (!interestTokens.isEmpty()) {
            String hay = (title + " " + reqSkillsCsv).toLowerCase(Locale.ROOT);
            if (interestTokens.stream().anyMatch(hay::contains)) {
                bonus += 10;
                reasons.add("Matches your career interests");
            }
        }
        int finalMatch = Math.max(5, Math.min(99, (int) Math.round(skillScore * 0.75 + bonus)));
        if (reasons.isEmpty()) reasons.add("Open opportunity matching general graduation profile");

        return map("opportunityType", type, "opportunityId", id, "title", title, "companyName", companyName,
                "location", location, "compensation", compensation, "deadline", deadline,
                "matchPercentage", finalMatch, "matchedSkills", matchedSkills, "missingSkills", missingSkills,
                "reasons", reasons);
    }

    private SkillRepairPlan buildPlanEntity(Student student, String skill) {
        SkillRepairPlan p = new SkillRepairPlan();
        p.student = student;
        p.skillName = skill;
        p.learningTopics = topicsFor(skill);
        p.weeklyGoal = "Dedicate 4 hours this week to " + skill + " fundamentals and one applied lab.";
        p.practiceTasks = String.join("|", tasksFor(skill));
        p.miniProject = "Build a documented mini project demonstrating " + skill + " and submit proof in Proof-of-Skill.";
        p.totalTasks = 3;
        return p;
    }

    private Map<String, Object> proofView(SkillProof p) {
        return map("id", p.id, "studentId", p.student.id, "studentName", p.student.fullName,
                "branch", p.student.branch, "skillName", p.skillName, "proofType", p.proofType,
                "title", p.title, "evidenceUrl", p.evidenceUrl, "description", p.description,
                "status", p.status, "evaluatorName", p.evaluatorName, "evaluatorFeedback", p.evaluatorFeedback,
                "submittedAt", p.submittedAt, "reviewedAt", p.reviewedAt);
    }

    private Map<String, Object> repairPlanView(SkillRepairPlan p) {
        List<String> taskTexts = Arrays.asList(p.practiceTasks.split("\\|"));
        List<Map<String, Object>> tasks = new ArrayList<>();
        for (int i = 0; i < taskTexts.size(); i++) {
            tasks.add(map("index", i, "label", taskTexts.get(i), "done", (p.completedMask & (1 << i)) != 0));
        }
        return map("id", p.id, "skillName", p.skillName, "learningTopics", p.learningTopics,
                "weeklyGoal", p.weeklyGoal, "tasks", tasks, "miniProject", p.miniProject,
                "progressPercent", p.progressPercent, "reassessed", p.reassessed, "createdAt", p.createdAt);
    }

    private static int averageCategory(List<Map<String, Object>> nodes, String category) {
        return (int) Math.round(nodes.stream()
                .filter(n -> category.equalsIgnoreCase((String) n.get("category")))
                .mapToInt(n -> (Integer) n.get("score"))
                .average().orElse(0));
    }

    private static String topicsFor(String skill) {
        return switch (norm(skill)) {
            case "spring boot" -> "REST Controllers, Spring Data JPA, Validation, Exception Handling, MySQL integration";
            case "java" -> "OOP, Collections Framework, Streams, Exception Handling, Concurrency Basics";
            case "sql", "mysql" -> "SELECT/JOINs, GROUP BY/HAVING, Subqueries, Indexing, Schema Normalization";
            case "react" -> "Components, Hooks (useState/useEffect), Fetch API State, Form Validation";
            case "python" -> "Data Structures, Functions, File/JSON Handling, Pandas Basics, Problem Solving";
            default -> "Core concepts, syntax & patterns, debugging workflows, and real-world API integration in " + skill;
        };
    }

    private static List<String> tasksFor(String skill) {
        return List.of(
                "Review core concepts & solve 5 practice exercises in " + skill,
                "Implement a working code module or query using " + skill,
                "Upload project/GitHub proof and pass a skill verification check"
        );
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

    private Student studentFor(Long id) {
        return students.findByUser_Id(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
    }

    private static Set<String> splitNorm(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(",")).map(SkillIntelligenceService::norm)
                .filter(s -> !s.isBlank()).collect(Collectors.toCollection(LinkedHashSet::new));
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
