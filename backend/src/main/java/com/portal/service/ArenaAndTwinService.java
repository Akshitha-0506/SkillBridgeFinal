package com.portal.service;

import com.portal.dto.InnovationDtos.*;
import com.portal.entity.*;
import com.portal.repository.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ArenaAndTwinService {
    private static final Map<String, List<String>> CAREER_BLUEPRINTS = new LinkedHashMap<>();
    static {
        CAREER_BLUEPRINTS.put("Java Developer", List.of("Java", "Spring Boot", "REST API", "SQL", "MySQL", "Git"));
        CAREER_BLUEPRINTS.put("AI Engineer", List.of("Python", "Machine Learning", "Data Analysis", "SQL", "Cloud Computing", "Problem Solving"));
        CAREER_BLUEPRINTS.put("Data Analyst", List.of("Python", "SQL", "Data Analysis", "Power BI", "Communication", "Problem Solving"));
        CAREER_BLUEPRINTS.put("Python Developer", List.of("Python", "REST API", "SQL", "Git", "Cloud Computing", "Problem Solving"));
        CAREER_BLUEPRINTS.put("Full Stack Developer", List.of("JavaScript", "React", "Java", "Spring Boot", "SQL", "Git"));
        CAREER_BLUEPRINTS.put("Cloud Engineer", List.of("Cloud Computing", "AWS", "Docker", "Python", "Git", "Communication"));
    }

    private final UserRepository users;
    private final StudentRepository students;
    private final CompanyRepository companies;
    private final StudentSkillRepository studentSkills;
    private final SkillProofRepository skillProofs;
    private final IndustryChallengeRepository challenges;
    private final ChallengeSubmissionRepository submissions;
    private final ProjectTeamRepository teams;
    private final TeamInvitationRepository invitations;
    private final InterviewSessionRepository interviewSessions;
    private final PortalService portalService;

    public ArenaAndTwinService(UserRepository users, StudentRepository students, CompanyRepository companies,
            StudentSkillRepository studentSkills, SkillProofRepository skillProofs,
            IndustryChallengeRepository challenges, ChallengeSubmissionRepository submissions,
            ProjectTeamRepository teams, TeamInvitationRepository invitations,
            InterviewSessionRepository interviewSessions, PortalService portalService) {
        this.users = users;
        this.students = students;
        this.companies = companies;
        this.studentSkills = studentSkills;
        this.skillProofs = skillProofs;
        this.challenges = challenges;
        this.submissions = submissions;
        this.teams = teams;
        this.invitations = invitations;
        this.interviewSessions = interviewSessions;
        this.portalService = portalService;
    }

    // 2. FUTURE CAREER DIGITAL TWIN
    @Transactional(readOnly = true)
    public Map<String, Object> careerDigitalTwin(Long userId, String requestedCareer) {
        Student student = studentFor(userId);
        List<StudentSkill> owned = studentSkills.findByStudent_Id(student.id);
        Set<String> ownedNorm = owned.stream().map(ss -> norm(ss.skill.name)).collect(Collectors.toSet());
        long verifiedCount = skillProofs.countByStudent_IdAndStatus(student.id, "VERIFIED");

        String selected = CAREER_BLUEPRINTS.keySet().stream()
                .filter(k -> k.equalsIgnoreCase(requestedCareer == null ? "" : requestedCareer.trim()))
                .findFirst().orElse("Java Developer");

        List<Map<String, Object>> comparisons = new ArrayList<>();
        Map<String, Object> selectedDetail = null;

        for (var entry : CAREER_BLUEPRINTS.entrySet()) {
            String career = entry.getKey();
            List<String> req = entry.getValue();
            List<String> have = req.stream().filter(s -> ownedNorm.contains(norm(s))).toList();
            List<String> missing = req.stream().filter(s -> !ownedNorm.contains(norm(s))).toList();
            int baseReadiness = (int) Math.round(have.size() * 100.0 / req.size());
            int readiness = Math.min(100, baseReadiness + (int) Math.min(10, verifiedCount * 3));
            String level = readiness >= 80 ? "Job Ready" : readiness >= 50 ? "Intermediate Twin" : "Foundation Stage";

            Map<String, Object> card = map(
                    "career", career,
                    "currentSkillLevel", level,
                    "readinessProgress", readiness,
                    "requiredSkills", req,
                    "matchedSkills", have,
                    "missingSkills", missing,
                    "roadmap", buildCareerRoadmap(career, missing)
            );
            comparisons.add(card);
            if (career.equals(selected)) selectedDetail = card;
        }

        comparisons.sort(Comparator.comparingInt((Map<String, Object> c) -> (Integer) c.get("readinessProgress")).reversed());
        return map("selected", selectedDetail, "comparisons", comparisons,
                "ownedSkillsCount", owned.size(), "verifiedProofs", verifiedCount);
    }

    // 4. INDUSTRY PROBLEM CHALLENGE ARENA
    @Transactional
    public Map<String, Object> createChallenge(Long companyUserId, ChallengeCreateRequest request) {
        Company company = companyFor(companyUserId);
        IndustryChallenge ch = new IndustryChallenge();
        ch.company = company;
        ch.title = request.title().trim();
        ch.domain = request.domain().trim();
        ch.requiredSkills = request.requiredSkills().trim();
        ch.problemStatement = request.problemStatement().trim();
        ch.deadline = request.deadline();
        ch.prizeOrReward = request.prizeOrReward();
        IndustryChallenge saved = challenges.save(ch);

        // Notify students matching at least one required skill (up to 25)
        Set<String> req = splitNorm(saved.requiredSkills);
        students.findAll().stream().limit(25).forEach(st -> {
            Set<String> owned = studentSkills.findByStudent_Id(st.id).stream()
                    .map(ss -> norm(ss.skill.name)).collect(Collectors.toSet());
            if (req.isEmpty() || req.stream().anyMatch(owned::contains)) {
                portalService.pushNotification(st.user,
                        "New Industry Challenge: '" + saved.title + "' by " + company.companyName + " (Deadline " + saved.deadline + ").");
            }
        });
        return challengeView(saved, List.of());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listChallenges(Long userId) {
        User u = user(userId);
        List<IndustryChallenge> list = "COMPANY".equals(u.role)
                ? challenges.findByCompany_IdOrderByCreatedAtDesc(companyFor(userId).id)
                : challenges.findAllByOrderByCreatedAtDesc();

        return list.stream().map(ch -> {
            List<ChallengeSubmission> subs = submissions.findByChallenge_IdOrderBySubmittedAtDesc(ch.id);
            List<ChallengeSubmission> visible = "STUDENT".equals(u.role)
                    ? subs.stream().filter(s -> s.student.user.id.equals(userId)).toList()
                    : subs;
            return challengeView(ch, visible);
        }).toList();
    }

    @Transactional
    public Map<String, Object> submitChallenge(Long studentUserId, Long challengeId, ChallengeSubmitRequest request) {
        Student student = studentFor(studentUserId);
        IndustryChallenge ch = challenges.findById(challengeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Challenge not found"));
        ChallengeSubmission sub = new ChallengeSubmission();
        sub.challenge = ch;
        sub.student = student;
        sub.teamOrSoloName = request.teamOrSoloName().trim();
        sub.solutionSummary = request.solutionSummary().trim();
        sub.repoOrDemoUrl = request.repoOrDemoUrl() == null || request.repoOrDemoUrl().isBlank() ? null : request.repoOrDemoUrl().trim();
        ChallengeSubmission saved = submissions.save(sub);

        portalService.pushNotification(ch.company.user,
                "New challenge submission for '" + ch.title + "' from " + saved.teamOrSoloName + ".");
        return submissionView(saved);
    }

    @Transactional
    public Map<String, Object> evaluateSubmission(Long companyUserId, Long submissionId, ChallengeEvaluateRequest request) {
        Company company = companyFor(companyUserId);
        ChallengeSubmission sub = submissions.findById(submissionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Submission not found"));
        if (!sub.challenge.company.id.equals(company.id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot evaluate another company's challenge submission");
        }
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("REVIEWED", "SHORTLISTED", "WINNER").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be REVIEWED, SHORTLISTED, or WINNER");
        }
        sub.score = request.score();
        sub.status = status;
        sub.feedback = request.feedback();
        ChallengeSubmission saved = submissions.save(sub);

        portalService.pushNotification(sub.student.user,
                "Challenge update for '" + sub.challenge.title + "': " + status + " (Score: " + saved.score + "/100).");
        return submissionView(saved);
    }

    // 5. AI TEAM FORMATION
    @Transactional(readOnly = true)
    public Map<String, Object> teamRecommendations(Long studentUserId) {
        Student me = studentFor(studentUserId);
        Set<String> mySkills = studentSkills.findByStudent_Id(me.id).stream()
                .map(ss -> norm(ss.skill.name)).collect(Collectors.toSet());

        List<String> targetStack = List.of("java", "python", "react", "sql", "cloud computing", "communication");
        Set<String> missingInMyProfile = targetStack.stream()
                .filter(s -> !mySkills.contains(s)).collect(Collectors.toCollection(LinkedHashSet::new));

        List<Map<String, Object>> candidates = new ArrayList<>();
        for (Student other : students.findAll()) {
            if (other.id.equals(me.id)) continue;
            List<String> otherSkills = studentSkills.findByStudent_Id(other.id).stream()
                    .map(ss -> ss.skill.name).toList();
            List<String> complementary = otherSkills.stream()
                    .filter(s -> !mySkills.contains(norm(s))).toList();
            if (complementary.isEmpty()) continue;

            long stackCover = complementary.stream().filter(s -> missingInMyProfile.contains(norm(s))).count();
            int synergyScore = Math.min(98, 50 + (int) stackCover * 15 + complementary.size() * 5);
            candidates.add(map("studentId", other.id, "fullName", other.fullName,
                    "branch", other.branch, "collegeName", other.collegeName,
                    "skills", otherSkills, "complementarySkills", complementary,
                    "synergyScore", synergyScore));
        }
        candidates.sort(Comparator.comparingInt((Map<String, Object> c) -> (Integer) c.get("synergyScore")).reversed());
        return map("mySkills", mySkills, "suggestedPeers", candidates.stream().limit(8).toList());
    }

    @Transactional
    public Map<String, Object> createTeam(Long studentUserId, TeamCreateRequest request) {
        Student leader = studentFor(studentUserId);
        ProjectTeam team = new ProjectTeam();
        team.leader = leader;
        team.teamName = request.teamName().trim();
        team.projectTopic = request.projectTopic().trim();
        team.neededRoles = request.neededRoles();
        ProjectTeam saved = teams.save(team);

        if (request.inviteeStudentIds() != null) {
            for (Long inviteeId : request.inviteeStudentIds()) {
                if (inviteeId == null || inviteeId.equals(leader.id)) continue;
                students.findById(inviteeId).ifPresent(invitee -> {
                    if (invitations.findByTeam_IdAndInvitee_Id(saved.id, invitee.id).isEmpty()) {
                        TeamInvitation inv = new TeamInvitation();
                        inv.team = saved;
                        inv.invitee = invitee;
                        invitations.save(inv);
                        portalService.pushNotification(invitee.user,
                                leader.fullName + " invited you to join project team '" + saved.teamName + "' (" + saved.projectTopic + ").");
                    }
                });
            }
        }
        return teamView(saved);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listTeamsAndInvitations(Long studentUserId) {
        Student me = studentFor(studentUserId);
        List<Map<String, Object>> myTeams = teams.findByLeader_IdOrderByCreatedAtDesc(me.id).stream()
                .map(this::teamView).toList();
        List<Map<String, Object>> myInvites = invitations.findByInvitee_IdOrderByCreatedAtDesc(me.id).stream()
                .map(inv -> map("id", inv.id, "teamId", inv.team.id, "teamName", inv.team.teamName,
                        "projectTopic", inv.team.projectTopic, "leaderName", inv.team.leader.fullName,
                        "status", inv.status, "createdAt", inv.createdAt)).toList();
        return map("teams", myTeams, "invitations", myInvites);
    }

    @Transactional
    public Map<String, Object> respondInvitation(Long studentUserId, Long invitationId, TeamInviteResponseRequest request) {
        Student me = studentFor(studentUserId);
        TeamInvitation inv = invitations.findById(invitationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team invitation not found"));
        if (!inv.invitee.id.equals(me.id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your team invitation");
        }
        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ACCEPTED", "REJECTED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be ACCEPTED or REJECTED");
        }
        inv.status = status;
        invitations.save(inv);
        portalService.pushNotification(inv.team.leader.user,
                me.fullName + " " + status.toLowerCase(Locale.ROOT) + " your invitation for team '" + inv.team.teamName + "'.");
        return map("id", inv.id, "status", inv.status, "teamName", inv.team.teamName);
    }

    // 8. AI INTERVIEW SIMULATOR
    public Map<String, Object> interviewQuestionPack(String targetRole, String category, String companyFocus) {
        String cat = (category == null ? "TECHNICAL" : category.trim().toUpperCase(Locale.ROOT));
        String role = (targetRole == null || targetRole.isBlank()) ? "Software Engineer" : targetRole.trim();
        String comp = (companyFocus == null || companyFocus.isBlank()) ? "General Tech" : companyFocus.trim();
        List<String> qs = switch (cat) {
            case "HR" -> List.of(
                    "Tell me about a time you resolved a team conflict or tight deadline while working on a project.",
                    "Why are you interested in " + comp + " as a " + role + "?",
                    "What is one technical mistake you made and what process change did you adopt afterward?"
            );
            case "COMPANY" -> List.of(
                    "How do your skills and projects align with " + comp + "'s engineering standards for a " + role + "?",
                    "Describe how you would test and deploy a high-traffic feature for " + comp + ".",
                    "What metrics would you monitor after releasing a new API endpoint?"
            );
            default -> List.of(
                    "Explain how you design a REST API with validation, pagination, and proper HTTP status codes for a " + role + " role.",
                    "How do database indexes, transactions, and JOINs improve reliability and performance in MySQL?",
                    "Walk through time/space complexity trade-offs in a problem you solved using maps, trees, or graphs."
            );
        };
        return map("targetRole", role, "category", cat, "companyFocus", comp, "questions", qs);
    }

    @Transactional
    public Map<String, Object> submitInterviewPractice(Long studentUserId, InterviewSimStartRequest request) {
        Student student = studentFor(studentUserId);
        String cat = request.category().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("TECHNICAL", "HR", "COMPANY", "ROLE").contains(cat)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category must be TECHNICAL, HR, COMPANY, or ROLE");
        }
        Map<String, Object> pack = interviewQuestionPack(request.targetRole(), cat, request.companyFocus());
        @SuppressWarnings("unchecked")
        List<String> qs = (List<String>) pack.get("questions");
        List<String> ans = request.answers() == null ? List.of() : request.answers();

        int totalWords = 0;
        int keywordHits = 0;
        List<String> keywords = List.of("api", "sql", "index", "transaction", "complexity", "test", "team", "result", "metric", "improved", "built", "cache", "scale");
        List<String> suggestions = new ArrayList<>();

        for (int i = 0; i < qs.size(); i++) {
            String a = i < ans.size() && ans.get(i) != null ? ans.get(i).trim() : "";
            int words = a.isBlank() ? 0 : a.split("\\s+").length;
            totalWords += words;
            String lower = a.toLowerCase(Locale.ROOT);
            long hits = keywords.stream().filter(lower::contains).count();
            keywordHits += (int) hits;
            if (words < 15) suggestions.add("Q" + (i + 1) + ": Expand your explanation with concrete architecture/STAR details (aim for 25+ words).");
        }

        int score = (int) Math.min(97, Math.max(25, 30 + Math.min(40, totalWords / 3) + Math.min(27, keywordHits * 5)));
        if (keywordHits < 3) suggestions.add("Include concrete engineering keywords (transactions, indexing, complexity, measurable metrics).");
        if (suggestions.isEmpty()) suggestions.add("Strong structured responses with clear technical depth and examples.");

        InterviewSession session = new InterviewSession();
        session.student = student;
        session.targetRole = request.targetRole().trim();
        session.category = cat;
        session.companyFocus = request.companyFocus();
        session.questionsText = String.join(" | ", qs);
        session.answersText = String.join(" | ", ans);
        session.readinessScore = score;
        session.feedback = String.join(" ", suggestions);
        InterviewSession saved = interviewSessions.save(session);

        return sessionView(saved, suggestions);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listInterviewHistory(Long studentUserId) {
        Student student = studentFor(studentUserId);
        return interviewSessions.findByStudent_IdOrderByPracticedAtDesc(student.id).stream()
                .map(s -> sessionView(s, List.of(s.feedback))).toList();
    }

    // Helpers
    private static List<String> buildCareerRoadmap(String career, List<String> missing) {
        List<String> steps = new ArrayList<>();
        if (missing.isEmpty()) {
            steps.add("All core skills for " + career + " are present — submit Proof-of-Skill evidence to earn Verified badges.");
        } else {
            steps.add("Step 1 (Weeks 1–2): Master " + missing.get(0) + " fundamentals and complete guided exercises.");
            if (missing.size() > 1) steps.add("Step 2 (Weeks 3–4): Build an integrated mini-project using " + String.join(" & ", missing.subList(0, Math.min(2, missing.size()))) + ".");
        }
        steps.add("Step 3: Pass the Online DSA & Full-Stack Assessments (60%+ benchmark).");
        steps.add("Step 4: Practice 2+ rounds in the AI Interview Simulator and apply via Opportunity Radar.");
        return steps;
    }

    private Map<String, Object> challengeView(IndustryChallenge ch, List<ChallengeSubmission> subs) {
        return map("id", ch.id, "companyName", ch.company.companyName, "title", ch.title, "domain", ch.domain,
                "requiredSkills", ch.requiredSkills, "problemStatement", ch.problemStatement, "deadline", ch.deadline,
                "prizeOrReward", ch.prizeOrReward, "status", ch.status,
                "submissionCount", subs.size(),
                "submissions", subs.stream().map(this::submissionView).toList());
    }

    private Map<String, Object> submissionView(ChallengeSubmission s) {
        return map("id", s.id, "challengeId", s.challenge.id, "studentId", s.student.id,
                "studentName", s.student.fullName, "teamOrSoloName", s.teamOrSoloName,
                "solutionSummary", s.solutionSummary, "repoOrDemoUrl", s.repoOrDemoUrl,
                "score", s.score, "status", s.status, "feedback", s.feedback, "submittedAt", s.submittedAt);
    }

    private Map<String, Object> teamView(ProjectTeam t) {
        List<Map<String, Object>> invites = invitations.findByTeam_Id(t.id).stream()
                .map(i -> map("id", i.id, "inviteeName", i.invitee.fullName, "status", i.status)).toList();
        return map("id", t.id, "teamName", t.teamName, "projectTopic", t.projectTopic,
                "neededRoles", t.neededRoles, "leaderName", t.leader.fullName, "members", invites);
    }

    private Map<String, Object> sessionView(InterviewSession s, List<String> suggestions) {
        return map("id", s.id, "targetRole", s.targetRole, "category", s.category,
                "companyFocus", s.companyFocus, "readinessScore", s.readinessScore,
                "feedback", s.feedback, "suggestions", suggestions, "practicedAt", s.practicedAt);
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
    }

    private Student studentFor(Long id) {
        return students.findByUser_Id(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
    }

    private Company companyFor(Long id) {
        return companies.findByUser_Id(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found"));
    }

    private static Set<String> splitNorm(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        return Arrays.stream(csv.split(",")).map(ArenaAndTwinService::norm)
                .filter(s -> !s.isBlank()).collect(Collectors.toSet());
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }
}
