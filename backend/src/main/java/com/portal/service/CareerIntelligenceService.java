package com.portal.service;

import com.portal.dto.PortalDtos.*;
import com.portal.entity.*;
import com.portal.repository.*;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CareerIntelligenceService {
    private static final List<String> KNOWN_SKILLS = List.of(
            "Java", "Spring Boot", "Python", "SQL", "MySQL", "React", "JavaScript", "TypeScript",
            "Node.js", "REST API", "Cloud Computing", "AWS", "Azure", "Docker", "Kubernetes",
            "Git", "Data Analysis", "Power BI", "Machine Learning", "HTML", "CSS", "C++",
            "Communication", "Problem Solving", "Teamwork", "Leadership", "Adaptability"
    );
    private static final List<String> ACTION_VERBS = List.of(
            "built", "designed", "implemented", "developed", "optimized", "automated",
            "deployed", "architected", "analyzed", "led", "created", "improved", "reduced"
    );

    private final UserRepository users;
    private final StudentRepository students;
    private final CollegeRepository colleges;
    private final CompanyRepository companies;
    private final StudentSkillRepository studentSkills;
    private final CompanyRequiredSkillRepository requiredSkills;
    private final InternshipRepository internships;
    private final PlacementRepository placements;
    private final ApplicationRepository applications;
    private final ResumeAnalysisRepository resumeAnalyses;
    private final AssessmentAttemptRepository assessmentAttempts;
    private final TrackedExternalJobRepository trackedJobs;
    private final AcademicRecordRepository academicRecords;
    private final PortalService portalService;

    public CareerIntelligenceService(UserRepository users, StudentRepository students,
            CollegeRepository colleges, CompanyRepository companies,
            StudentSkillRepository studentSkills, CompanyRequiredSkillRepository requiredSkills,
            InternshipRepository internships, PlacementRepository placements,
            ApplicationRepository applications, ResumeAnalysisRepository resumeAnalyses,
            AssessmentAttemptRepository assessmentAttempts, TrackedExternalJobRepository trackedJobs,
            PortalService portalService) {
        this(users, students, colleges, companies, studentSkills, requiredSkills, internships,
                placements, applications, resumeAnalyses, assessmentAttempts, trackedJobs, null, portalService);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CareerIntelligenceService(UserRepository users, StudentRepository students,
            CollegeRepository colleges, CompanyRepository companies,
            StudentSkillRepository studentSkills, CompanyRequiredSkillRepository requiredSkills,
            InternshipRepository internships, PlacementRepository placements,
            ApplicationRepository applications, ResumeAnalysisRepository resumeAnalyses,
            AssessmentAttemptRepository assessmentAttempts, TrackedExternalJobRepository trackedJobs,
            AcademicRecordRepository academicRecords, PortalService portalService) {
        this.users = users;
        this.students = students;
        this.colleges = colleges;
        this.companies = companies;
        this.studentSkills = studentSkills;
        this.requiredSkills = requiredSkills;
        this.internships = internships;
        this.placements = placements;
        this.applications = applications;
        this.resumeAnalyses = resumeAnalyses;
        this.assessmentAttempts = assessmentAttempts;
        this.trackedJobs = trackedJobs;
        this.academicRecords = academicRecords;
        this.portalService = portalService;
    }

    // 1. AI-based personalized skill recommendations
    @Transactional(readOnly = true)
    public Map<String, Object> skillRecommendations(Long userId) {
        Student student = studentFor(userId);
        List<StudentSkill> owned = studentSkills.findByStudent_Id(student.id);
        Map<String, String> ownedMap = new LinkedHashMap<>();
        for (StudentSkill ss : owned) {
            ownedMap.put(norm(ss.skill.name), ss.proficiency == null ? "INTERMEDIATE" : ss.proficiency);
        }

        Map<String, Integer> demand = demandFrequency();
        int totalTarget = Math.max(1, demand.size());
        long matchedCount = demand.keySet().stream().filter(ownedMap::containsKey).count();
        int currentMatch = (int) Math.round(matchedCount * 100.0 / totalTarget);

        List<Map<String, Object>> recommendations = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : demand.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .toList()) {
            String key = entry.getKey();
            String label = prettySkill(key);
            int count = entry.getValue();
            if (!ownedMap.containsKey(key)) {
                int boost = (int) Math.max(5, Math.round(100.0 / totalTarget));
                String priority = count >= 3 ? "High" : count == 2 ? "Medium" : "Growth";
                recommendations.add(map(
                        "skill", label,
                        "category", isSoftSkill(label) ? "SOFT" : "TECHNICAL",
                        "priority", priority,
                        "demandCount", count,
                        "matchBoost", boost,
                        "reason", recommendationReason(student, label, count, false),
                        "learningPath", learningPathFor(label)
                ));
            } else if ("BEGINNER".equalsIgnoreCase(ownedMap.get(key)) && recommendations.size() < 8) {
                recommendations.add(map(
                        "skill", label,
                        "category", isSoftSkill(label) ? "SOFT" : "TECHNICAL",
                        "priority", "Upgrade",
                        "demandCount", count,
                        "matchBoost", 4,
                        "reason", recommendationReason(student, label, count, true),
                        "learningPath", "Advance from Beginner to Intermediate with a portfolio project in " + label
                ));
            }
        }

        List<Map<String, Object>> careerTracks = List.of(
                trackFit("Full-Stack Software Engineer", List.of("Java", "Spring Boot", "REST API", "SQL", "React", "Git"), ownedMap.keySet()),
                trackFit("Data & Analytics Engineer", List.of("Python", "SQL", "Data Analysis", "Power BI", "Cloud Computing"), ownedMap.keySet()),
                trackFit("Cloud & DevOps Associate", List.of("Cloud Computing", "AWS", "Docker", "Git", "Python", "Communication"), ownedMap.keySet())
        );

        return map(
                "currentMatchPercentage", currentMatch,
                "ownedCount", owned.size(),
                "recommendations", recommendations.stream().limit(8).toList(),
                "careerTracks", careerTracks,
                "branch", student.branch
        );
    }

    // 2. Automated resume analysis
    @Transactional
    public Map<String, Object> analyzeResume(Long userId, ResumeAnalyzeRequest request) {
        Student student = studentFor(userId);
        String text = extractResumeText(request);
        if (text.isBlank() || text.length() < 40) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Please paste your resume text (at least 40 characters) or upload a .txt/.md/.docx file.");
        }

        String lower = text.toLowerCase(Locale.ROOT);
        List<String> extracted = new ArrayList<>();
        for (String skill : KNOWN_SKILLS) {
            if (containsWord(lower, skill.toLowerCase(Locale.ROOT))) {
                extracted.add(skill);
            }
        }

        Set<String> targetSet = new LinkedHashSet<>(demandFrequency().keySet());
        if (request.targetRole() != null && !request.targetRole().isBlank()) {
            targetSet.addAll(roleSkillHints(request.targetRole()));
        }
        Set<String> extractedNorm = extracted.stream().map(CareerIntelligenceService::norm).collect(Collectors.toSet());
        List<String> missing = targetSet.stream()
                .filter(s -> !extractedNorm.contains(s))
                .map(CareerIntelligenceService::prettySkill)
                .limit(8)
                .toList();

        Map<String, Boolean> sections = new LinkedHashMap<>();
        sections.put("Contact details", lower.contains("@") || Pattern.compile("\\d{10}").matcher(lower).find());
        sections.put("Education / CGPA", lower.contains("education") || lower.contains("b.tech") || lower.contains("cgpa") || lower.contains("gpa") || lower.contains("university"));
        sections.put("Technical skills", lower.contains("skill") || extracted.size() >= 3);
        sections.put("Projects", lower.contains("project") || lower.contains("built") || lower.contains("developed"));
        sections.put("Experience / Internships", lower.contains("intern") || lower.contains("experience") || lower.contains("worked"));
        sections.put("Certifications / Achievements", lower.contains("certif") || lower.contains("award") || lower.contains("achievement"));

        long sectionHits = sections.values().stream().filter(Boolean::booleanValue).count();
        long actionHits = ACTION_VERBS.stream().filter(v -> containsWord(lower, v)).count();
        boolean hasMetrics = Pattern.compile("\\b\\d+\\s*(%|ms|x|users|students|hours|lpa)\\b").matcher(lower).find();

        int score = (int) Math.min(98, Math.max(25,
                20 + sectionHits * 8 + Math.min(24, extracted.size() * 4) + Math.min(10, actionHits * 2) + (hasMetrics ? 8 : 0)));

        List<String> strengths = new ArrayList<>();
        if (extracted.size() >= 4) strengths.add("Strong keyword alignment across " + extracted.size() + " recognized industry skills.");
        if (sections.get("Projects")) strengths.add("Includes practical project experience demonstrating applied capability.");
        if (actionHits >= 2) strengths.add("Uses impactful engineering action verbs (" + actionHits + " detected).");
        if (hasMetrics) strengths.add("Contains quantified results or measurable impact metrics.");
        if (strengths.isEmpty()) strengths.add("Resume structure is readable and ready for targeted skill enrichment.");

        List<String> improvements = new ArrayList<>();
        sections.forEach((sec, ok) -> {
            if (!ok) improvements.add("Add a clear " + sec + " section to improve recruiter & ATS screening.");
        });
        if (!hasMetrics) improvements.add("Quantify project outcomes with numbers (e.g., latency reduced by 30%, 500+ users).");
        if (!missing.isEmpty()) improvements.add("Consider adding high-demand skills you practice: " + String.join(", ", missing.stream().limit(4).toList()) + ".");

        String summary = "ATS Readiness " + score + "/100 for " + (request.targetRole() == null || request.targetRole().isBlank() ? "Early-Career Tech Roles" : request.targetRole().trim())
                + ". Detected " + extracted.size() + " skills and " + sectionHits + "/6 core sections.";

        ResumeAnalysis saved = new ResumeAnalysis();
        saved.student = student;
        saved.fileName = (request.fileName() == null || request.fileName().isBlank()) ? "Pasted Resume" : request.fileName().trim();
        saved.targetRole = (request.targetRole() == null || request.targetRole().isBlank()) ? "Software & Data Roles" : request.targetRole().trim();
        saved.resumeText = text.length() > 15000 ? text.substring(0, 15000) : text;
        saved.atsScore = score;
        saved.extractedSkills = String.join(", ", extracted);
        saved.missingSkills = String.join(", ", missing);
        saved.strengths = String.join(" | ", strengths);
        saved.improvements = String.join(" | ", improvements);
        saved.summary = summary;
        resumeAnalyses.save(saved);

        portalService.pushNotification(student.user, "Resume analysis complete: ATS score " + score + "/100 (" + extracted.size() + " skills detected).");
        return resumeView(saved, sections);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> latestResumeAnalysis(Long userId) {
        Student student = studentFor(userId);
        return resumeAnalyses.findTopByStudent_IdOrderByAnalyzedAtDesc(student.id)
                .map(r -> resumeView(r, Map.of()))
                .orElse(map("empty", true));
    }

    // 3. Advanced student skill assessment
    @Transactional(readOnly = true)
    public Map<String, Object> skillAssessmentMatrix(Long userId) {
        Student student = studentFor(userId);
        List<StudentSkill> owned = studentSkills.findByStudent_Id(student.id);
        List<AssessmentAttempt> attempts = assessmentAttempts.findByStudent_IdOrderByCompletedAtDesc(student.id);
        Optional<ResumeAnalysis> resume = resumeAnalyses.findTopByStudent_IdOrderByAnalyzedAtDesc(student.id);
        Set<String> resumeSkills = resume.map(r -> splitCsvNorm(r.extractedSkills)).orElse(Set.of());
        Set<String> verifiedByQuiz = attempts.stream()
                .filter(a -> a.passed)
                .map(a -> norm(a.assessmentKey.replace("skill-", "")))
                .collect(Collectors.toSet());
        boolean codingPassed = attempts.stream().anyMatch(a -> a.passed && "CODING".equalsIgnoreCase(a.category));
        Map<String, Integer> demand = demandFrequency();

        List<Map<String, Object>> breakdown = new ArrayList<>();
        int techSum = 0, techCount = 0, softSum = 0, softCount = 0, verifiedCount = 0;

        for (StudentSkill ss : owned) {
            String prof = ss.proficiency == null ? "INTERMEDIATE" : ss.proficiency.toUpperCase(Locale.ROOT);
            int base = switch (prof) {
                case "ADVANCED" -> 86;
                case "BEGINNER" -> 48;
                default -> 70;
            };
            String key = norm(ss.skill.name);
            boolean inResume = resumeSkills.contains(key);
            boolean quizVerified = verifiedByQuiz.contains(key) || (codingPassed && List.of("java", "python", "sql", "javascript", "react", "spring boot").contains(key));
            int mastery = Math.min(100, base + (inResume ? 7 : 0) + (quizVerified ? 10 : 0));
            if (quizVerified) verifiedCount++;

            int dCount = demand.getOrDefault(key, 0);
            String demandLevel = dCount >= 3 ? "High demand" : dCount >= 1 ? "In demand" : "Specialized";
            String badge = quizVerified ? "Verified" : mastery >= 78 ? "Proficient" : "Developing";

            if ("SOFT".equalsIgnoreCase(ss.skill.category)) {
                softSum += mastery;
                softCount++;
            } else {
                techSum += mastery;
                techCount++;
            }

            breakdown.add(map(
                    "name", ss.skill.name,
                    "category", ss.skill.category,
                    "proficiency", prof,
                    "masteryScore", mastery,
                    "verified", quizVerified,
                    "inResume", inResume,
                    "badge", badge,
                    "demandLevel", demandLevel
            ));
        }

        int overall = breakdown.isEmpty() ? 0 : (int) Math.round((techSum + softSum) * 1.0 / breakdown.size());
        return map(
                "overallSkillIndex", overall,
                "technicalAverage", techCount == 0 ? 0 : Math.round(techSum * 1.0f / techCount),
                "softSkillAverage", softCount == 0 ? 0 : Math.round(softSum * 1.0f / softCount),
                "verifiedCount", verifiedCount,
                "totalSkills", breakdown.size(),
                "skills", breakdown,
                "verificationQuestions", skillVerificationQuestions()
        );
    }

    @Transactional
    public Map<String, Object> verifySkill(Long userId, SkillVerifyRequest request) {
        Student student = studentFor(userId);
        Map<String, String> answers = request.answers() == null ? Map.of() : request.answers();
        Map<String, String> expected = Map.of("q1", "B", "q2", "C", "q3", "A");
        int correct = 0;
        for (var e : expected.entrySet()) {
            if (e.getValue().equalsIgnoreCase(answers.getOrDefault(e.getKey(), ""))) correct++;
        }
        int pct = (int) Math.round(correct * 100.0 / expected.size());
        boolean passed = pct >= 66;

        AssessmentAttempt attempt = new AssessmentAttempt();
        attempt.student = student;
        attempt.assessmentKey = "skill-" + norm(request.skillName());
        attempt.title = request.skillName().trim() + " Skill Verification";
        attempt.category = "SKILL_VERIFY";
        attempt.score = correct;
        attempt.maxScore = expected.size();
        attempt.percentage = pct;
        attempt.passed = passed;
        attempt.feedback = passed ? "Skill badge verified for " + request.skillName().trim() + "."
                : "Score 66%+ to earn the verified badge for " + request.skillName().trim() + ".";
        assessmentAttempts.save(attempt);

        portalService.pushNotification(student.user, attempt.title + ": scored " + pct + "% (" + (passed ? "Verified" : "Retry available") + ").");
        return map("skillName", request.skillName().trim(), "score", correct, "maxScore", expected.size(),
                "percentage", pct, "passed", passed, "feedback", attempt.feedback);
    }

    // 4. Integration with external job portals
    @Transactional(readOnly = true)
    public Map<String, Object> listExternalJobs(Long userId, String source, String type, String query) {
        Student student = studentFor(userId);
        Set<String> mine = studentSkills.findByStudent_Id(student.id).stream()
                .map(ss -> norm(ss.skill.name)).collect(Collectors.toSet());
        Set<String> trackedIds = trackedJobs.findByStudent_IdOrderByTrackedAtDesc(student.id).stream()
                .map(t -> t.externalId).collect(Collectors.toSet());

        List<Map<String, Object>> catalog = externalJobCatalog();
        List<Map<String, Object>> filtered = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);

        for (Map<String, Object> job : catalog) {
            String portalName = (String) job.get("portalName");
            String jobType = (String) job.get("jobType");
            if (source != null && !source.isBlank() && !portalName.equalsIgnoreCase(source)) continue;
            if (type != null && !type.isBlank() && !jobType.equalsIgnoreCase(type)) continue;

            @SuppressWarnings("unchecked")
            List<String> reqSkills = (List<String>) job.get("skills");
            String haystack = (job.get("title") + " " + job.get("companyName") + " " + job.get("location") + " " + String.join(" ", reqSkills)).toLowerCase(Locale.ROOT);
            if (!q.isBlank() && !haystack.contains(q)) continue;

            List<String> matched = reqSkills.stream().filter(s -> mine.contains(norm(s))).toList();
            List<String> missing = reqSkills.stream().filter(s -> !mine.contains(norm(s))).toList();
            int matchPct = reqSkills.isEmpty() ? 0 : (int) Math.round(matched.size() * 100.0 / reqSkills.size());

            Map<String, Object> enriched = new LinkedHashMap<>(job);
            enriched.put("matchedSkills", matched);
            enriched.put("missingSkills", missing);
            enriched.put("matchPercentage", matchPct);
            enriched.put("tracked", trackedIds.contains(job.get("externalId")));
            filtered.add(enriched);
        }

        filtered.sort(Comparator.comparingInt((Map<String, Object> j) -> (Integer) j.get("matchPercentage")).reversed());
        return map("jobs", filtered, "portals", List.of("LinkedIn", "Indeed", "Naukri", "Internshala"),
                "trackedCount", trackedIds.size());
    }

    @Transactional
    public Map<String, Object> trackExternalJob(Long userId, TrackExternalJobRequest request) {
        Student student = studentFor(userId);
        TrackedExternalJob entry = trackedJobs.findByStudent_IdAndExternalId(student.id, request.externalId())
                .orElseGet(TrackedExternalJob::new);
        entry.student = student;
        entry.externalId = request.externalId().trim();
        entry.portalName = request.portalName().trim();
        entry.title = request.title().trim();
        entry.companyName = request.companyName().trim();
        entry.location = request.location();
        entry.jobType = request.jobType();
        entry.applyUrl = request.applyUrl();
        entry.status = (request.status() == null || request.status().isBlank()) ? "TRACKED" : request.status().trim().toUpperCase(Locale.ROOT);
        entry.trackedAt = Instant.now();
        TrackedExternalJob saved = trackedJobs.save(entry);

        portalService.pushNotification(student.user, "Tracked external " + saved.portalName + " role: " + saved.title + " at " + saved.companyName + ".");
        return trackedJobView(saved);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listTrackedExternalJobs(Long userId) {
        Student student = studentFor(userId);
        return trackedJobs.findByStudent_IdOrderByTrackedAtDesc(student.id).stream()
                .map(this::trackedJobView).toList();
    }

    // 5. Online aptitude and coding assessments
    @Transactional(readOnly = true)
    public Map<String, Object> listAssessments(Long userId) {
        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
        List<Map<String, Object>> catalog = assessmentCatalog().stream().map(a -> {
            Map<String, Object> publicView = new LinkedHashMap<>(a);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> questions = (List<Map<String, Object>>) a.get("questions");
            List<Map<String, Object>> sanitized = questions.stream().map(q -> map(
                    "id", q.get("id"),
                    "prompt", q.get("prompt"),
                    "options", q.get("options")
            )).toList();
            publicView.put("questions", sanitized);
            return publicView;
        }).toList();

        List<Map<String, Object>> history = listAttempts(userId);
        return map("role", user.role, "assessments", catalog, "attempts", history);
    }

    @Transactional
    public Map<String, Object> submitAssessment(Long userId, String key, AssessmentSubmitRequest request) {
        Student student = studentFor(userId);
        Map<String, Object> spec = assessmentCatalog().stream()
                .filter(a -> key.equalsIgnoreCase((String) a.get("key")))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assessment not found"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> questions = (List<Map<String, Object>>) spec.get("questions");
        Map<String, String> submitted = request.answers() == null ? Map.of() : request.answers();

        int score = 0;
        int maxScore = questions.size();
        List<Map<String, Object>> review = new ArrayList<>();
        for (Map<String, Object> q : questions) {
            String qid = (String) q.get("id");
            String correct = (String) q.get("answer");
            String given = submitted.getOrDefault(qid, "");
            boolean ok = correct.equalsIgnoreCase(given);
            if (ok) score++;
            review.add(map("id", qid, "correct", ok, "expected", correct, "given", given, "explanation", q.get("explanation")));
        }

        boolean hasCodingTask = spec.get("codingPrompt") != null;
        boolean codingPassed = false;
        String codingNote = null;
        if (hasCodingTask) {
            maxScore += 2;
            String code = request.codeSubmission() == null ? "" : request.codeSubmission();
            String requiredFn = (String) spec.get("codingFunction");
            boolean hasFn = requiredFn != null && code.contains(requiredFn);
            boolean hasLogic = code.contains("return") && (code.contains("for") || code.contains("while") || code.contains("Map") || code.contains("Set") || code.contains("reduce") || code.contains("SELECT"));
            if (hasFn && hasLogic) {
                score += 2;
                codingPassed = true;
                codingNote = "Coding solution structure and logic checks passed (+2/2 pts).";
            } else if (!code.isBlank()) {
                score += 1;
                codingNote = "Partial credit (+1/2 pts): ensure function `" + requiredFn + "` returns the computed result.";
            } else {
                codingNote = "No coding solution submitted (0/2 pts).";
            }
        }

        int pct = (int) Math.round(score * 100.0 / Math.max(1, maxScore));
        boolean passed = pct >= 60;

        AssessmentAttempt attempt = new AssessmentAttempt();
        attempt.student = student;
        attempt.assessmentKey = (String) spec.get("key");
        attempt.title = (String) spec.get("title");
        attempt.category = (String) spec.get("category");
        attempt.score = score;
        attempt.maxScore = maxScore;
        attempt.percentage = pct;
        attempt.passed = passed;
        attempt.feedback = passed ? "Passed benchmark (" + pct + "%). Added to your verified readiness profile."
                : "Scored " + pct + "%. Review the explanations and retake to reach 60%+. ";
        AssessmentAttempt saved = assessmentAttempts.save(attempt);

        portalService.pushNotification(student.user, saved.title + " completed: " + pct + "% (" + (passed ? "Passed" : "Needs review") + ").");
        return map("attempt", attemptView(saved), "review", review, "codingPassed", codingPassed, "codingNote", codingNote);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listAttempts(Long userId) {
        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
        if ("STUDENT".equals(user.role)) {
            Student student = studentFor(userId);
            return assessmentAttempts.findByStudent_IdOrderByCompletedAtDesc(student.id).stream()
                    .map(this::attemptView).toList();
        }
        return assessmentAttempts.findTop30ByOrderByCompletedAtDesc().stream()
                .map(this::attemptView).toList();
    }

    // 7. Advanced placement analytics
    @Transactional(readOnly = true)
    public Map<String, Object> placementAnalytics(Long userId) {
        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
        List<Student> scopedStudents;
        List<Application> scopedApplications;

        if ("COLLEGE".equals(user.role)) {
            College college = colleges.findByUser_Id(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "College not found"));
            scopedStudents = students.findByCollegeNameContainingIgnoreCase(college.collegeName);
            Set<Long> ids = scopedStudents.stream().map(s -> s.id).collect(Collectors.toSet());
            scopedApplications = applications.findAll().stream().filter(a -> ids.contains(a.student.id)).toList();
        } else if ("COMPANY".equals(user.role)) {
            Company company = companies.findByUser_Id(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));
            scopedStudents = students.findAll();
            Set<String> owned = new HashSet<>();
            internships.findByCompany_Id(company.id).forEach(i -> owned.add("INTERNSHIP:" + i.id));
            placements.findByCompany_Id(company.id).forEach(p -> owned.add("PLACEMENT:" + p.id));
            scopedApplications = applications.findAll().stream()
                    .filter(a -> owned.contains(a.opportunityType + ":" + a.opportunityId)).toList();
        } else {
            scopedStudents = students.findAll();
            scopedApplications = applications.findAll();
        }

        long placedCount = scopedStudents.stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
        double avgCgpa = scopedStudents.stream().map(s -> s.cgpa).filter(Objects::nonNull)
                .mapToDouble(java.math.BigDecimal::doubleValue).average().orElse(0.0);
        double avgAttendance = scopedStudents.stream().map(s -> s.attendancePercentage).filter(Objects::nonNull)
                .mapToDouble(java.math.BigDecimal::doubleValue).average().orElse(0.0);
        double placementRate = scopedStudents.isEmpty() ? 0.0 : Math.round(placedCount * 1000.0 / scopedStudents.size()) / 10.0;

        // Funnel stages
        List<String> stageOrder = List.of("APPLIED", "UNDER_REVIEW", "SHORTLISTED", "INTERVIEW", "SELECTED", "REJECTED");
        long totalApps = Math.max(1, scopedApplications.size());
        List<Map<String, Object>> funnel = new ArrayList<>();
        for (String stage : stageOrder) {
            long count = scopedApplications.stream().filter(a -> stage.equalsIgnoreCase(a.status)).count();
            funnel.add(map("stage", stage, "count", count, "sharePercent", Math.round(count * 100.0 / totalApps)));
        }

        // Branch breakdown
        Map<String, List<Student>> byBranch = scopedStudents.stream()
                .collect(Collectors.groupingBy(s -> s.branch == null ? "Other" : s.branch, LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> branchBreakdown = new ArrayList<>();
        for (var entry : byBranch.entrySet()) {
            List<Student> list = entry.getValue();
            long branchPlaced = list.stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
            double branchCgpa = list.stream().map(s -> s.cgpa).filter(Objects::nonNull)
                    .mapToDouble(java.math.BigDecimal::doubleValue).average().orElse(0.0);
            branchBreakdown.add(map(
                    "branch", entry.getKey(),
                    "students", list.size(),
                    "placed", branchPlaced,
                    "placementRate", list.isEmpty() ? 0 : Math.round(branchPlaced * 100.0 / list.size()),
                    "avgCgpa", Math.round(branchCgpa * 100.0) / 100.0
            ));
        }

        // CTC package distribution
        List<Placement> openPlacements = placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now());
        Map<String, Long> packageBuckets = new LinkedHashMap<>();
        packageBuckets.put("Under 5 LPA", 0L);
        packageBuckets.put("5 - 8 LPA", 0L);
        packageBuckets.put("8 - 12 LPA", 0L);
        packageBuckets.put("12+ LPA", 0L);
        for (Placement p : openPlacements) {
            double lpa = extractLpa(p.salaryPackage);
            if (lpa < 5) packageBuckets.merge("Under 5 LPA", 1L, Long::sum);
            else if (lpa < 8) packageBuckets.merge("5 - 8 LPA", 1L, Long::sum);
            else if (lpa < 12) packageBuckets.merge("8 - 12 LPA", 1L, Long::sum);
            else packageBuckets.merge("12+ LPA", 1L, Long::sum);
        }

        // Skill demand vs supply
        Map<String, Integer> demand = demandFrequency();
        Map<String, Long> supply = new HashMap<>();
        for (Student s : scopedStudents) {
            for (StudentSkill ss : studentSkills.findByStudent_Id(s.id)) {
                supply.merge(norm(ss.skill.name), 1L, Long::sum);
            }
        }
        int denom = Math.max(1, scopedStudents.size());
        List<Map<String, Object>> skillGap = demand.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(8)
                .map(e -> {
                    long have = supply.getOrDefault(e.getKey(), 0L);
                    int coverage = (int) Math.round(have * 100.0 / denom);
                    return map("skill", prettySkill(e.getKey()), "demandRoles", e.getValue(),
                            "studentCoveragePercent", coverage, "gapPercent", Math.max(0, 100 - coverage));
                }).toList();

        double avgAssessment = assessmentAttempts.findAll().stream()
                .mapToInt(a -> a.percentage).average().orElse(0.0);

        List<Double> lpaValues = openPlacements.stream().map(p -> extractLpa(p.salaryPackage)).filter(v -> v > 0).toList();
        double highestPackage = lpaValues.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double averagePackage = lpaValues.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        String topDepartment = branchBreakdown.stream()
                .max(Comparator.comparingLong(b -> ((Number) b.get("placementRate")).longValue()))
                .map(b -> (String) b.get("branch")).orElse("—");

        List<Map<String, Object>> skillDistribution = supply.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .map(e -> map("skill", prettySkill(e.getKey()), "students", e.getValue())).toList();

        List<Map<String, Object>> semesterTrend = new ArrayList<>();
        if (academicRecords != null) {
            Set<Long> scopedIds = scopedStudents.stream().map(s -> s.id).collect(Collectors.toSet());
            Map<Integer, List<AcademicRecord>> bySem = academicRecords.findAll().stream()
                    .filter(ar -> scopedIds.contains(ar.student.id))
                    .collect(Collectors.groupingBy(ar -> ar.semester, TreeMap::new, Collectors.toList()));
            for (var e : bySem.entrySet()) {
                double semCgpa = e.getValue().stream().mapToDouble(a -> a.cgpa.doubleValue()).average().orElse(0.0);
                semesterTrend.add(map("semester", "Sem " + e.getKey(), "avgCgpa", Math.round(semCgpa * 100.0) / 100.0));
            }
        }

        return map(
                "role", user.role,
                "overview", map(
                        "totalStudents", scopedStudents.size(),
                        "placedStudents", placedCount,
                        "notPlacedStudents", Math.max(0, scopedStudents.size() - placedCount),
                        "placementRate", placementRate,
                        "averageCgpa", Math.round(avgCgpa * 100.0) / 100.0,
                        "averageAttendance", Math.round(avgAttendance * 10.0) / 10.0,
                        "totalApplications", scopedApplications.size(),
                        "activePlacements", openPlacements.size(),
                        "activeInternships", internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now()).size(),
                        "totalCompanies", companies.count(),
                        "totalColleges", colleges.count(),
                        "highestPackage", highestPackage > 0 ? highestPackage + " LPA" : "—",
                        "averagePackage", averagePackage > 0 ? (Math.round(averagePackage * 10.0) / 10.0) + " LPA" : "—",
                        "topDepartment", topDepartment,
                        "averageAssessmentScore", Math.round(avgAssessment)
                ),
                "funnel", funnel,
                "branchBreakdown", branchBreakdown,
                "packageDistribution", packageBuckets.entrySet().stream()
                        .map(e -> map("band", e.getKey(), "count", e.getValue())).toList(),
                "skillGap", skillGap,
                "skillDistribution", skillDistribution,
                "semesterTrend", semesterTrend
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> publicOverview() {
        List<Student> allStudents = students.findAll();
        long placed = allStudents.stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
        List<Placement> activeJobs = placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now());
        List<Internship> activeInts = internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now());
        List<Double> lpas = activeJobs.stream().map(p -> extractLpa(p.salaryPackage)).filter(v -> v > 0).toList();
        double maxLpa = lpas.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double avgLpa = lpas.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

        Map<String, List<Student>> byBranch = allStudents.stream()
                .collect(Collectors.groupingBy(s -> s.branch == null ? "Other" : s.branch, LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> branches = new ArrayList<>();
        for (var e : byBranch.entrySet()) {
            long bPlaced = e.getValue().stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
            long rate = e.getValue().isEmpty() ? 0 : Math.round(bPlaced * 100.0 / e.getValue().size());
            branches.add(map("branch", e.getKey(), "students", e.getValue().size(), "placed", bPlaced, "placementRate", rate));
        }
        String topDept = branches.stream().max(Comparator.comparingLong(b -> (Long) b.get("placementRate")))
                .map(b -> (String) b.get("branch")).orElse("—");

        Map<String, Long> skillSupply = new HashMap<>();
        for (Student s : allStudents) {
            for (StudentSkill ss : studentSkills.findByStudent_Id(s.id)) {
                skillSupply.merge(prettySkill(norm(ss.skill.name)), 1L, Long::sum);
            }
        }
        List<Map<String, Object>> skillDist = skillSupply.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(8)
                .map(e -> map("skill", e.getKey(), "count", e.getValue())).toList();

        List<Map<String, Object>> semTrend = new ArrayList<>();
        if (academicRecords != null) {
            Map<Integer, List<AcademicRecord>> bySem = academicRecords.findAll().stream()
                    .collect(Collectors.groupingBy(ar -> ar.semester, TreeMap::new, Collectors.toList()));
            for (var e : bySem.entrySet()) {
                double semCgpa = e.getValue().stream().mapToDouble(a -> a.cgpa.doubleValue()).average().orElse(0.0);
                semTrend.add(map("semester", "Sem " + e.getKey(), "avgCgpa", Math.round(semCgpa * 100.0) / 100.0));
            }
        }

        List<Map<String, Object>> companyRows = companies.findAll().stream().map(c -> map(
                "name", c.companyName, "industry", c.industryType, "location", c.location,
                "vacancies", placements.findByCompany_Id(c.id).size() + internships.findByCompany_Id(c.id).size()
        )).toList();

        return map(
                "totalColleges", colleges.count(),
                "totalStudents", allStudents.size(),
                "totalCompanies", companies.count(),
                "availableJobs", activeJobs.size(),
                "availableInternships", activeInts.size(),
                "placedStudents", placed,
                "notPlacedStudents", Math.max(0, allStudents.size() - placed),
                "highestPackage", maxLpa > 0 ? maxLpa + " LPA" : "—",
                "averagePackage", avgLpa > 0 ? (Math.round(avgLpa * 10.0) / 10.0) + " LPA" : "—",
                "topDepartment", topDept,
                "departments", branches,
                "skillDistribution", skillDist,
                "semesterTrend", semTrend,
                "companies", companyRows
        );
    }

    // Helpers
    private Map<String, Integer> demandFrequency() {
        Map<String, Integer> freq = new LinkedHashMap<>();
        for (CompanyRequiredSkill rs : requiredSkills.findAll()) {
            freq.merge(norm(rs.skill.name), 1, Integer::sum);
        }
        for (Placement p : placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now())) {
            for (String token : p.requiredSkills.split(",")) {
                if (!token.isBlank()) freq.merge(norm(token), 1, Integer::sum);
            }
        }
        for (Internship i : internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate.now())) {
            for (String token : i.requiredSkills.split(",")) {
                if (!token.isBlank()) freq.merge(norm(token), 1, Integer::sum);
            }
        }
        if (freq.isEmpty()) {
            List.of("Java", "Spring Boot", "SQL", "Python", "React", "REST API", "Cloud Computing", "Communication")
                    .forEach(s -> freq.put(norm(s), 2));
        }
        return freq;
    }

    private String extractResumeText(ResumeAnalyzeRequest request) {
        if (request.resumeText() != null && !request.resumeText().isBlank()) {
            return request.resumeText().trim();
        }
        if (request.fileBase64() == null || request.fileBase64().isBlank()) return "";
        try {
            String base64 = request.fileBase64();
            int comma = base64.indexOf(',');
            if (comma >= 0) base64 = base64.substring(comma + 1);
            byte[] bytes = Base64.getDecoder().decode(base64);
            String name = request.fileName() == null ? "" : request.fileName().toLowerCase(Locale.ROOT);
            if (name.endsWith(".docx")) {
                try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
                    ZipEntry entry;
                    while ((entry = zis.getNextEntry()) != null) {
                        if ("word/document.xml".equals(entry.getName())) {
                            String xml = new String(zis.readAllBytes(), StandardCharsets.UTF_8);
                            return xml.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
                        }
                    }
                }
            }
            return new String(bytes, StandardCharsets.UTF_8).replaceAll("[^\\x20-\\x7E\\r\\n]", " ").trim();
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read uploaded resume file. Try pasting text or uploading .txt/.docx.");
        }
    }

    private Map<String, Object> resumeView(ResumeAnalysis r, Map<String, Boolean> sections) {
        return map(
                "empty", false,
                "id", r.id,
                "fileName", r.fileName,
                "targetRole", r.targetRole,
                "atsScore", r.atsScore,
                "extractedSkills", splitCsvList(r.extractedSkills),
                "missingSkills", splitCsvList(r.missingSkills),
                "strengths", splitPipeList(r.strengths),
                "improvements", splitPipeList(r.improvements),
                "sectionChecklist", sections,
                "summary", r.summary,
                "analyzedAt", r.analyzedAt
        );
    }

    private Map<String, Object> attemptView(AssessmentAttempt a) {
        return map(
                "id", a.id,
                "studentName", a.student.fullName,
                "branch", a.student.branch,
                "assessmentKey", a.assessmentKey,
                "title", a.title,
                "category", a.category,
                "score", a.score,
                "maxScore", a.maxScore,
                "percentage", a.percentage,
                "passed", a.passed,
                "feedback", a.feedback,
                "completedAt", a.completedAt
        );
    }

    private Map<String, Object> trackedJobView(TrackedExternalJob j) {
        return map(
                "id", j.id,
                "externalId", j.externalId,
                "portalName", j.portalName,
                "title", j.title,
                "companyName", j.companyName,
                "location", j.location,
                "jobType", j.jobType,
                "applyUrl", j.applyUrl,
                "status", j.status,
                "trackedAt", j.trackedAt
        );
    }

    private static Map<String, Object> trackFit(String track, List<String> core, Set<String> owned) {
        List<String> have = core.stream().filter(s -> owned.contains(norm(s))).toList();
        List<String> next = core.stream().filter(s -> !owned.contains(norm(s))).toList();
        int fit = (int) Math.round(have.size() * 100.0 / core.size());
        return map("track", track, "fitPercentage", fit, "matchedSkills", have, "nextSkills", next);
    }

    private static List<Map<String, Object>> assessmentCatalog() {
        return List.of(
                map(
                        "key", "aptitude-quant",
                        "title", "Quantitative & Logical Aptitude",
                        "category", "APTITUDE",
                        "durationMinutes", 15,
                        "difficulty", "Placement Standard",
                        "description", "Number systems, percentages, time-work, probability, and logical series used in campus drives.",
                        "questions", List.of(
                                q("q1", "A student scores 45% in Test 1 and improves by 20% relative to Test 1 in Test 2. What is the Test 2 score?",
                                        List.of("A. 50%", "B. 54%", "C. 65%", "D. 55%"), "B", "45 + (20% of 45) = 45 + 9 = 54%."),
                                q("q2", "If 6 developers finish a module in 10 days, how many days will 10 developers take at the same pace?",
                                        List.of("A. 5 days", "B. 8 days", "C. 6 days", "D. 4 days"), "C", "Total work = 6 x 10 = 60 dev-days; 60 / 10 = 6 days."),
                                q("q3", "Find the next number in the series: 3, 7, 15, 31, 63, ?",
                                        List.of("A. 127", "B. 125", "C. 95", "D. 129"), "A", "Each term is (previous x 2) + 1: 63 x 2 + 1 = 127."),
                                q("q4", "What is the probability of getting a sum of 7 when rolling two fair six-sided dice?",
                                        List.of("A. 1/12", "B. 1/9", "C. 1/6", "D. 5/36"), "C", "6 favorable pairs out of 36 outcomes = 6/36 = 1/6."),
                                q("q5", "A train 180m long passes a pole in 9 seconds. What is its speed in km/h?",
                                        List.of("A. 64 km/h", "B. 72 km/h", "C. 60 km/h", "D. 80 km/h"), "B", "Speed = 180/9 = 20 m/s = 20 x 18/5 = 72 km/h.")
                        )
                ),
                map(
                        "key", "aptitude-verbal",
                        "title", "Analytical & Verbal Reasoning",
                        "category", "APTITUDE",
                        "durationMinutes", 10,
                        "difficulty", "Core Screening",
                        "description", "Reading precision, syllogisms, grammar clarity, and workplace reasoning.",
                        "questions", List.of(
                                q("q1", "All APIs are endpoints. Some endpoints are public. Which conclusion necessarily follows?",
                                        List.of("A. All APIs are public", "B. Some public things are endpoints", "C. No API is public", "D. All endpoints are APIs"),
                                        "B", "'Some endpoints are public' converts directly to 'Some public things are endpoints'."),
                                q("q2", "Choose the most concise professional phrasing: 'Due to the fact that the server was overloaded...'",
                                        List.of("A. Because the server was overloaded...", "B. Owing to the reason that...", "C. On account of the fact...", "D. In view of server load being..."),
                                        "A", "'Because' replaces wordy prepositional phrases cleanly."),
                                q("q3", "If 'CLOUD' is coded as 'DMPVE', how is 'SKILL' coded?",
                                        List.of("A. TLJMM", "B. TLKMM", "C. RLJKK", "D. TLMNN"),
                                        "A", "Each letter shifts +1 forward in the alphabet: S->T, K->L, I->J, L->M, L->M.")
                        )
                ),
                map(
                        "key", "coding-dsa",
                        "title", "DSA & Coding Challenge",
                        "category", "CODING",
                        "durationMinutes", 25,
                        "difficulty", "Technical Round",
                        "description", "Algorithmic complexity questions plus a live JavaScript Two-Sum coding problem.",
                        "codingFunction", "twoSum",
                        "codingPrompt", "Write a JavaScript function `twoSum(nums, target)` that returns the indices `[i, j]` of the two numbers adding up to `target`.",
                        "codingStarter", "function twoSum(nums, target) {\n  const seen = new Map();\n  for (let i = 0; i < nums.length; i++) {\n    const need = target - nums[i];\n    if (seen.has(need)) return [seen.get(need), i];\n    seen.set(nums[i], i);\n  }\n  return [];\n}",
                        "codingTestSample", "twoSum([2, 7, 11, 15], 9) -> [0, 1]",
                        "questions", List.of(
                                q("q1", "What is the average time complexity of HashMap lookup in Java / JS Map?",
                                        List.of("A. O(n)", "B. O(log n)", "C. O(1)", "D. O(n log n)"), "C", "Hash table lookups run in O(1) average time."),
                                q("q2", "Which traversal of a Binary Search Tree yields elements in sorted ascending order?",
                                        List.of("A. Preorder", "B. Inorder", "C. Postorder", "D. Level order"), "B", "Inorder (Left, Root, Right) visits BST nodes in sorted order."),
                                q("q3", "Which data structure best implements Breadth-First Search (BFS) on a graph?",
                                        List.of("A. Stack", "B. Queue", "C. PriorityQueue only", "D. LinkedHashSet"), "B", "BFS explores neighbors level by level using a FIFO Queue.")
                        )
                ),
                map(
                        "key", "coding-fullstack",
                        "title", "Java, SQL & Backend Engineering",
                        "category", "CODING",
                        "durationMinutes", 20,
                        "difficulty", "Full-Stack Role",
                        "description", "SQL query logic, REST API status codes, Spring Boot architecture, and string algorithm coding.",
                        "codingFunction", "isBalanced",
                        "codingPrompt", "Write a JavaScript function `isBalanced(str)` that returns `true` if brackets `()`, `{}`, `[]` are balanced.",
                        "codingStarter", "function isBalanced(str) {\n  const stack = [];\n  const pairs = { ')': '(', '}': '{', ']': '[' };\n  for (const ch of str) {\n    if ('({['.includes(ch)) stack.push(ch);\n    else if (pairs[ch] && stack.pop() !== pairs[ch]) return false;\n  }\n  return stack.length === 0;\n}",
                        "codingTestSample", "isBalanced('({[]})') -> true",
                        "questions", List.of(
                                q("q1", "Which HTTP status code is most appropriate when a POST request creates a new resource?",
                                        List.of("A. 200 OK", "B. 201 Created", "C. 204 No Content", "D. 409 Conflict"), "B", "201 Created indicates a new resource was successfully created."),
                                q("q2", "In SQL, which clause filters grouped aggregate rows (such as COUNT(*) > 3)?",
                                        List.of("A. WHERE", "B. ORDER BY", "C. HAVING", "D. DISTINCT"), "C", "HAVING filters groups after GROUP BY aggregation."),
                                q("q3", "What does Spring Boot's @Transactional annotation primarily ensure?",
                                        List.of("A. Automatic JSON caching", "B. Atomic database commit/rollback boundaries", "C. CORS headers", "D. Password hashing"),
                                        "B", "@Transactional wraps method execution in a database transaction boundary.")
                        )
                )
        );
    }

    private static List<Map<String, Object>> skillVerificationQuestions() {
        return List.of(
                q("q1", "When designing a scalable feature, which practice improves maintainability most?",
                        List.of("A. Copy-pasting logic across files", "B. Modularizing shared helpers & clear API contracts", "C. Ignoring input validation"), "B", ""),
                q("q2", "How do you validate that a change works reliably before shipping?",
                        List.of("A. Skip tests if it compiles", "B. Rely only on manual guesses", "C. Run automated unit/integration checks on edge cases"), "C", ""),
                q("q3", "What is the best first step when debugging an unexpected API 400 error?",
                        List.of("A. Inspect the request payload and server validation response", "B. Restart the OS immediately", "C. Delete database tables"), "A", "")
        );
    }

    private static List<Map<String, Object>> externalJobCatalog() {
        return List.of(
                extJob("LN-901", "LinkedIn", "Associate Software Engineer (Java / Spring Boot)", "Infosys", "Hyderabad", "Job", "7.5 LPA", "2 days ago",
                        List.of("Java", "Spring Boot", "REST API", "SQL", "Git"), "https://www.linkedin.com/jobs/search/?keywords=Java%20Spring%20Boot"),
                extJob("IN-402", "Indeed", "Frontend Developer Intern (React)", "Zoho Corp", "Chennai", "Internship", "₹25,000 / month", "1 day ago",
                        List.of("React", "JavaScript", "HTML", "CSS", "Git"), "https://in.indeed.com/jobs?q=React+Intern"),
                extJob("NK-318", "Naukri", "Data Analyst – Campus Graduate", "Deloitte India", "Bengaluru", "Job", "8.2 LPA", "3 days ago",
                        List.of("Python", "SQL", "Data Analysis", "Power BI", "Communication"), "https://www.naukri.com/data-analyst-jobs"),
                extJob("IS-512", "Internshala", "Cloud & DevOps Engineering Intern", "Razorpay", "Bengaluru / Remote", "Internship", "₹30,000 / month", "Today",
                        List.of("Cloud Computing", "AWS", "Docker", "Python", "Git"), "https://internshala.com/internships/cloud-computing-internship"),
                extJob("LN-905", "LinkedIn", "Full-Stack Developer (MERN / Java)", "TCS Digital", "Hyderabad", "Job", "9.0 LPA", "4 days ago",
                        List.of("JavaScript", "React", "Java", "MySQL", "REST API"), "https://www.linkedin.com/jobs/search/?keywords=Full%20Stack%20Developer"),
                extJob("NK-329", "Naukri", "Junior QA & Automation Engineer", "Accenture", "Pune", "Job", "6.5 LPA", "5 days ago",
                        List.of("Java", "Python", "SQL", "Problem Solving", "Teamwork"), "https://www.naukri.com/qa-automation-jobs"),
                extJob("IS-530", "Internshala", "AI / Machine Learning Research Intern", "Fractal Analytics", "Remote", "Internship", "₹28,000 / month", "2 days ago",
                        List.of("Python", "Machine Learning", "Data Analysis", "SQL"), "https://internshala.com/internships/machine-learning-internship"),
                extJob("IN-419", "Indeed", "Cloud Support Associate", "Amazon Web Services", "Hyderabad", "Job", "11.5 LPA", "Today",
                        List.of("Cloud Computing", "AWS", "Python", "Communication", "Problem Solving"), "https://in.indeed.com/jobs?q=Cloud+Support+Associate")
        );
    }

    private static Map<String, Object> extJob(String id, String portal, String title, String company,
            String location, String type, String compensation, String posted, List<String> skills, String url) {
        return map("externalId", id, "portalName", portal, "title", title, "companyName", company,
                "location", location, "jobType", type, "compensation", compensation, "postedAgo", posted,
                "skills", skills, "applyUrl", url);
    }

    private static Map<String, Object> q(String id, String prompt, List<String> options, String answer, String explanation) {
        return map("id", id, "prompt", prompt, "options", options, "answer", answer, "explanation", explanation);
    }

    private Student studentFor(Long userId) {
        return students.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found"));
    }

    private static String recommendationReason(Student student, String skill, int demandCount, boolean upgrade) {
        if (upgrade) {
            return "Requested by " + demandCount + " active openings; upgrading " + skill + " from Beginner boosts shortlist readiness.";
        }
        return "High-impact gap for " + student.branch + " profiles — demanded across " + demandCount + " employer requirements.";
    }

    private static String learningPathFor(String skill) {
        return switch (norm(skill)) {
            case "spring boot" -> "Build a 3-endpoint REST CRUD service with Spring Data JPA and MySQL.";
            case "react" -> "Create a responsive dashboard component consuming live JSON APIs.";
            case "cloud computing", "aws", "azure" -> "Deploy a containerized backend app and configure environment secrets.";
            case "sql", "mysql" -> "Practice JOINs, GROUP BY aggregations, and indexed queries on placement datasets.";
            case "data analysis", "power bi" -> "Clean a CSV dataset in Python and publish an interactive KPI report.";
            default -> "Complete a hands-on mini project using " + skill + " and add it to your profile.";
        };
    }

    private static List<String> roleSkillHints(String role) {
        String lower = role.toLowerCase(Locale.ROOT);
        if (lower.contains("data") || lower.contains("analyst")) return List.of("python", "sql", "data analysis", "power bi");
        if (lower.contains("cloud") || lower.contains("devops")) return List.of("cloud computing", "aws", "docker", "git", "python");
        if (lower.contains("frontend") || lower.contains("react")) return List.of("react", "javascript", "html", "css", "git");
        return List.of("java", "spring boot", "sql", "rest api", "git");
    }

    private static boolean isSoftSkill(String name) {
        return Set.of("communication", "problem solving", "teamwork", "leadership", "adaptability").contains(norm(name));
    }

    private static boolean containsWord(String text, String term) {
        if (term.equals("c++")) return text.contains("c++");
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(term) + "(?![a-z0-9])").matcher(text).find();
    }

    private static double extractLpa(String salary) {
        if (salary == null) return 0;
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(salary);
        return m.find() ? Double.parseDouble(m.group(1)) : 0;
    }

    private static Set<String> splitCsvNorm(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(",")).map(CareerIntelligenceService::norm)
                .filter(s -> !s.isBlank()).collect(Collectors.toSet());
    }

    private static List<String> splitCsvList(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList();
    }

    private static List<String> splitPipeList(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.split("\\s*\\|\\s*")).map(String::trim).filter(s -> !s.isBlank()).toList();
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private static String prettySkill(String normKey) {
        for (String s : KNOWN_SKILLS) {
            if (norm(s).equals(normKey)) return s;
        }
        if (normKey.isBlank()) return "";
        return Arrays.stream(normKey.split("\\s+"))
                .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1))
                .collect(Collectors.joining(" "));
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }
}
