package com.portal.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.portal.dto.PortalDtos.AssistantResponse;
import com.portal.entity.*;
import com.portal.repository.*;
import java.util.*;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssistantService {
    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);

    private final String endpoint;
    private final String apiKey;
    private final String deployment;
    private final String apiVersion;
    private final RestClient.Builder clientBuilder;
    private final StudentRepository students;
    private final CollegeRepository colleges;
    private final CompanyRepository companies;
    private final StudentSkillRepository studentSkills;
    private final CompanyRequiredSkillRepository requiredSkills;
    private final ProjectRepository projects;
    private final CertificationRepository certifications;
    private final AchievementRepository achievements;
    private final PlacementRepository placements;
    private final InternshipRepository internships;

    public AssistantService(
            @Value("${app.ai.azure.endpoint:}") String endpoint,
            @Value("${app.ai.azure.api-key:}") String apiKey,
            @Value("${app.ai.azure.deployment:}") String deployment,
            @Value("${app.ai.azure.api-version:2024-10-21}") String apiVersion,
            RestClient.Builder clientBuilder) {
        this(endpoint, apiKey, deployment, apiVersion, clientBuilder,
                null, null, null, null, null, null, null, null, null, null);
    }

    @Autowired
    public AssistantService(
            @Value("${app.ai.azure.endpoint:}") String endpoint,
            @Value("${app.ai.azure.api-key:}") String apiKey,
            @Value("${app.ai.azure.deployment:}") String deployment,
            @Value("${app.ai.azure.api-version:2024-10-21}") String apiVersion,
            RestClient.Builder clientBuilder,
            StudentRepository students,
            CollegeRepository colleges,
            CompanyRepository companies,
            StudentSkillRepository studentSkills,
            CompanyRequiredSkillRepository requiredSkills,
            ProjectRepository projects,
            CertificationRepository certifications,
            AchievementRepository achievements,
            PlacementRepository placements,
            InternshipRepository internships) {
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.deployment = deployment;
        this.apiVersion = apiVersion;
        this.clientBuilder = clientBuilder;
        this.students = students;
        this.colleges = colleges;
        this.companies = companies;
        this.studentSkills = studentSkills;
        this.requiredSkills = requiredSkills;
        this.projects = projects;
        this.certifications = certifications;
        this.achievements = achievements;
        this.placements = placements;
        this.internships = internships;
    }

    @Transactional(readOnly = true)
    public AssistantResponse answer(String role, String message) {
        return answer(null, role, message);
    }

    @Transactional(readOnly = true)
    public AssistantResponse answer(Long userId, String role, String message) {
        String instructions = instructionsFor(role);
        if (endpoint.isBlank() || apiKey.isBlank() || deployment.isBlank()) {
            return new AssistantResponse(builtInAnswer(userId, role, message));
        }

        try {
            AzureResponse response = clientBuilder.clone().baseUrl(endpoint).build()
                    .post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/openai/deployments/{deployment}/chat/completions")
                            .queryParam("api-version", apiVersion)
                            .build(deployment))
                    .header("api-key", apiKey)
                    .body(new AzureRequest(List.of(
                            new AzureMessage("system", instructions),
                            new AzureMessage("user", message))))
                    .retrieve()
                    .body(AzureResponse.class);

            if (response == null || response.choices() == null || response.choices().isEmpty()
                    || response.choices().get(0).message() == null
                    || response.choices().get(0).message().content() == null
                    || response.choices().get(0).message().content().isBlank()) {
                return new AssistantResponse(builtInAnswer(userId, role, message));
            }
            return new AssistantResponse(response.choices().get(0).message().content().trim());
        } catch (RestClientResponseException | ResourceAccessException exception) {
            log.warn("Azure OpenAI unavailable ({}); using built-in profile-aware assistant.", exception.getMessage());
            return new AssistantResponse(builtInAnswer(userId, role, message));
        }
    }

    private String builtInAnswer(Long userId, String role, String message) {
        String q = message == null ? "" : message.toLowerCase(Locale.ROOT);
        return switch (role) {
            case "STUDENT" -> studentBuiltIn(userId, q);
            case "COMPANY" -> companyBuiltIn(userId, q);
            case "COLLEGE" -> collegeBuiltIn(userId, q);
            case "ADMIN" -> adminBuiltIn();
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "The AI assistant is not available for this account type.");
        };
    }

    private String studentBuiltIn(Long userId, String q) {
        Student s = (userId != null && students != null) ? students.findByUser_Id(userId).orElse(null) : null;
        if (s == null) {
            return "Here is your student career guide:\n"
                    + "- Build your resume with Contact, Education, Skills, 2+ quantified Projects, and Certifications.\n"
                    + "- Open 'AI skill recommendations' to close top employer skill gaps.\n"
                    + "- Use 'Resume ATS, skill & coding tests' to score your resume and earn verified badges.";
        }

        List<StudentSkill> owned = studentSkills != null ? studentSkills.findByStudent_Id(s.id) : List.of();
        List<String> techSkills = owned.stream()
                .filter(ss -> !"SOFT".equalsIgnoreCase(ss.skill.category))
                .map(ss -> ss.skill.name).toList();
        List<String> softSkills = owned.stream()
                .filter(ss -> "SOFT".equalsIgnoreCase(ss.skill.category))
                .map(ss -> ss.skill.name).toList();
        List<Project> projList = projects != null ? projects.findByStudent_IdOrderByCompletedOnDesc(s.id) : List.of();
        List<Certification> certList = certifications != null ? certifications.findByStudent_IdOrderByIssuedOnDesc(s.id) : List.of();
        List<Achievement> achList = achievements != null ? achievements.findByStudent_IdOrderByAchievedOnDesc(s.id) : List.of();

        Set<String> ownedNorm = owned.stream().map(ss -> ss.skill.name.trim().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        List<String> missingReq = requiredSkills == null ? List.of() : requiredSkills.findAll().stream()
                .map(rs -> rs.skill.name)
                .filter(name -> !ownedNorm.contains(name.trim().toLowerCase(Locale.ROOT)))
                .distinct().limit(5).toList();

        String cgpaText = s.cgpa != null ? s.cgpa.toPlainString() + " / 10" : "Not recorded yet";
        String attText = s.attendancePercentage != null ? s.attendancePercentage.toPlainString() + "%" : "Not recorded yet";

        if (q.contains("resume") || q.contains("cv") || q.contains("build") || q.contains("profile")) {
            StringBuilder sb = new StringBuilder();
            sb.append("Here is a resume draft built directly from your MySQL profile:\n\n");
            sb.append(s.fullName.toUpperCase(Locale.ROOT)).append("\n");
            sb.append(s.user != null ? s.user.email : "").append(" | ").append(s.phoneNumber).append("\n");
            sb.append(s.collegeName).append(" · ").append(s.branch).append(" (Year ").append(s.yearOfStudy).append(")\n\n");

            sb.append("CAREER SUMMARY\n");
            sb.append(s.branch).append(" student (CGPA ").append(cgpaText).append(") with hands-on skills in ")
                    .append(techSkills.isEmpty() ? "software development & problem solving" : String.join(", ", techSkills))
                    .append(", seeking software/analytics internships and early-career engineering roles.\n\n");

            sb.append("EDUCATION\n");
            sb.append("- ").append(s.course == null || s.course.isBlank() ? "B.Tech" : s.course)
                    .append(" in ").append(s.branch).append(", ").append(s.collegeName)
                    .append(" | CGPA: ").append(cgpaText).append(" | Attendance: ").append(attText).append("\n\n");

            sb.append("SKILLS\n");
            sb.append("- Technical: ").append(techSkills.isEmpty() ? "Add technical skills in My Skills" : String.join(", ", techSkills)).append("\n");
            sb.append("- Soft & Communication: ").append(softSkills.isEmpty() ? "Communication, Problem Solving, Teamwork" : String.join(", ", softSkills)).append("\n\n");

            sb.append("PROJECTS\n");
            if (projList.isEmpty()) {
                sb.append("- No projects added yet — add 1–2 projects in 'Projects, certs & exams' on your dashboard with measurable impact (e.g., 'reduced latency by 30%').\n\n");
            } else {
                for (Project p : projList.stream().limit(4).toList()) {
                    sb.append("- ").append(p.title);
                    if (p.technologies != null && !p.technologies.isBlank()) sb.append(" (").append(p.technologies).append(")");
                    sb.append(": ").append(p.summary).append("\n");
                }
                sb.append("\n");
            }

            sb.append("CERTIFICATIONS & ACHIEVEMENTS\n");
            if (certList.isEmpty() && achList.isEmpty()) {
                sb.append("- Add certifications or coursework in your portfolio to boost ATS score.\n");
            } else {
                for (Certification c : certList.stream().limit(4).toList()) {
                    sb.append("- ").append(c.title).append(" — ").append(c.issuer).append(" (").append(c.issuedOn).append(")\n");
                }
                for (Achievement a : achList.stream().limit(3).toList()) {
                    sb.append("- ").append(a.title).append(a.scoreOrRank != null && !a.scoreOrRank.isBlank() ? " (" + a.scoreOrRank + ")" : "").append("\n");
                }
            }

            sb.append("\nNEXT TIPS: Paste this draft into 'Resume analyzer (ATS)' (Launch lab ->) to check your ATS score");
            if (!missingReq.isEmpty()) {
                sb.append(", and consider adding/learning: ").append(String.join(", ", missingReq));
            }
            sb.append(".");
            return sb.toString();
        }

        if (q.contains("skill") || q.contains("learn") || q.contains("next")) {
            return "Skill Roadmap for " + s.fullName + " (" + s.branch + "):\n"
                    + "- Current skills (" + owned.size() + "): "
                    + (owned.isEmpty() ? "None yet" : owned.stream().map(ss -> ss.skill.name).collect(Collectors.joining(", "))) + "\n"
                    + "- Top missing industry skills: "
                    + (missingReq.isEmpty() ? "Your profile already matches current employer requirements!" : String.join(", ", missingReq)) + "\n"
                    + "- Next action: Open 'AI skill recommendations' (skill-mapping.html) to add top-priority skills in one click, and verify them in 'Skill assessment'.";
        }

        if (q.contains("interview") || q.contains("prep") || q.contains("question")) {
            String focusSkills = techSkills.isEmpty() ? "Core CS, Data Structures & SQL" : String.join(", ", techSkills.stream().limit(3).toList());
            return "Tailored Interview Prep for " + s.fullName + " (" + focusSkills + "):\n"
                    + "1. Technical: Explain a challenging bug or optimization from your project work using " + focusSkills + ".\n"
                    + "2. Problem Solving: Practice Two-Sum, Balanced Parentheses, and SQL GROUP BY/HAVING in 'Aptitude & coding tests'.\n"
                    + "3. Behavioral (STAR): Describe a team deadline you met and how you communicated trade-offs.\n"
                    + "4. Academic readiness: Keep CGPA (" + cgpaText + ") and attendance (" + attText + ") updated in your 360° dashboard.";
        }

        return "Profile Summary for " + s.fullName + " (" + s.branch + ", CGPA " + cgpaText + "):\n"
                + "- Skills: " + owned.size() + " | Projects: " + projList.size() + " | Certifications: " + certList.size() + "\n"
                + (missingReq.isEmpty() ? "" : "- Recommended skills to learn next: " + String.join(", ", missingReq) + "\n")
                + "Ask me to 'build my resume', 'suggest skills to learn next', or 'help me prepare for an interview'!";
    }

    private String companyBuiltIn(Long userId, String q) {
        Company c = (userId != null && companies != null) ? companies.findByUser_Id(userId).orElse(null) : null;
        String name = c != null ? c.companyName : "Your Company";
        String industry = c != null ? c.industryType : "Technology";
        String location = c != null ? c.location : "Hybrid / India";
        List<String> reqs = (c != null && requiredSkills != null)
                ? requiredSkills.findByCompany_Id(c.id).stream().map(rs -> rs.skill.name).toList()
                : List.of("Java", "SQL", "REST API", "Problem Solving");
        String skillLine = reqs.isEmpty() ? "Java, SQL, REST API, Communication" : String.join(", ", reqs);

        if (q.contains("internship") || q.contains("job") || q.contains("draft") || q.contains("description")) {
            return "Draft Role Description for " + name + " (" + industry + "):\n\n"
                    + "Title: Early-Career Software / Analytics Engineer (" + location + ")\n"
                    + "Required Skills: " + skillLine + "\n"
                    + "Eligibility: B.Tech / Graduate students with CGPA >= 7.0 and <= 1 active backlog.\n"
                    + "Responsibilities:\n"
                    + "- Collaborate with engineering mentors to build, test, and deploy production features.\n"
                    + "- Write clean, maintainable code and participate in peer reviews.\n\n"
                    + "Tip: Post this on 'Campus drives & vacancies' or 'Internships' to automatically notify all eligible students in MySQL!";
        }
        if (q.contains("rubric") || q.contains("interview")) {
            return "Skills-Based Interview Rubric for " + name + ":\n"
                    + "1. Core Technical Proficiency (40%): Practical depth in " + skillLine + ".\n"
                    + "2. Problem Solving & Coding (30%): Clean algorithmic thinking & edge-case handling.\n"
                    + "3. Project Ownership (20%): Architecture decisions and measurable results.\n"
                    + "4. Communication & Collaboration (10%): Clarity in explaining trade-offs.";
        }
        if (q.contains("talent") || q.contains("search") || q.contains("student") || q.contains("candidate")) {
            long totalStudents = students != null ? students.count() : 0;
            String topMatches = (students != null && studentSkills != null) ? students.findAll().stream()
                    .limit(20)
                    .map(s -> {
                        List<String> sk = studentSkills.findByStudent_Id(s.id).stream().map(ss -> ss.skill.name).toList();
                        long matched = reqs.stream().filter(r -> sk.stream().anyMatch(x -> x.equalsIgnoreCase(r))).count();
                        return Map.entry(s, matched);
                    })
                    .filter(e -> e.getValue() > 0)
                    .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                    .limit(4)
                    .map(e -> e.getKey().fullName + " (" + e.getKey().branch + ", CGPA " + e.getKey().cgpa + ")")
                    .collect(Collectors.joining("; ")) : "";
            return name + " Talent Discovery (from " + totalStudents + " students in MySQL):\n"
                    + "- Top matching candidates for (" + skillLine + "): "
                    + (topMatches.isBlank() ? "Use 'Search student directory' or 'Eligible students' on your dashboard." : topMatches) + "\n"
                    + "- Open 'Career Twin & Arena' to publish a technical challenge or 'Company Dashboard -> Eligible students' for instant CGPA/skill filtering.";
        }
        int jobsCount = (c != null && placements != null) ? placements.findByCompany_Id(c.id).size() : 0;
        int intCount = (c != null && internships != null) ? internships.findByCompany_Id(c.id).size() : 0;
        return name + " Recruitment Assistant:\n"
                + "- Active postings: " + jobsCount + " placement roles, " + intCount + " internships.\n"
                + "- Required skills tracked: " + skillLine + "\n"
                + "Use 'Automatically identified eligible students' on your dashboard to filter candidates by CGPA, backlogs, skills, branch, and batch, and schedule interviews directly.";
    }

    private String collegeBuiltIn(Long userId, String q) {
        College c = (userId != null && colleges != null) ? colleges.findByUser_Id(userId).orElse(null) : null;
        String colName = c != null ? c.collegeName : "Your Institution";
        List<Student> colStudents = (c != null && students != null)
                ? students.findByCollegeNameContainingIgnoreCase(c.collegeName)
                : List.of();
        long placed = colStudents.stream().filter(s -> "PLACED".equalsIgnoreCase(s.placementStatus)).count();
        double avgCgpa = colStudents.stream().map(s -> s.cgpa).filter(Objects::nonNull)
                .mapToDouble(java.math.BigDecimal::doubleValue).average().orElse(0.0);
        double pct = colStudents.isEmpty() ? 0.0 : Math.round(placed * 1000.0 / colStudents.size()) / 10.0;

        return "Placement Planning Insights for " + colName + ":\n"
                + "- Enrolled students in MySQL: " + colStudents.size() + " | Placed: " + placed + " (" + pct + "%)\n"
                + "- Average CGPA: " + String.format(Locale.ROOT, "%.2f", avgCgpa) + "\n"
                + "- Recommended TPO actions:\n"
                + "  1. Use 'Excel / CSV import' to bulk-sync student & semester records without duplicates.\n"
                + "  2. Review 'Advanced placement analytics' to target branches with lower placement % or skill gaps.\n"
                + "  3. Complete background verification and approve OD requests for students interviewing with partner companies.";
    }

    private String adminBuiltIn() {
        long stuCount = students != null ? students.count() : 0;
        long colCount = colleges != null ? colleges.count() : 0;
        long compCount = companies != null ? companies.count() : 0;
        long jobCount = placements != null ? placements.count() : 0;
        long intCount = internships != null ? internships.count() : 0;
        return "SkillBridge Platform Governance Summary:\n"
                + "- Active records in MySQL: " + stuCount + " students, " + colCount + " colleges, " + compCount + " companies.\n"
                + "- Open marketplace: " + jobCount + " placement vacancies & " + intCount + " internships.\n"
                + "Use the Admin Dashboard to audit user accounts, verify student backgrounds, monitor virtual classes, broadcast system notices, or remove demo data.";
    }

    static String instructionsFor(String role) {
        return switch (role) {
            case "STUDENT" -> """
                    You are the SkillBridge student career assistant. Help with resume improvement, interview preparation,
                    career guidance, skill development, and internship preparation. Be practical and encouraging.
                    You cannot access portal records or recommend specific opportunities unless the user provides details.
                    Never ask for passwords, authentication tokens, or other credentials.
                    """;
            case "COMPANY" -> """
                    You are the SkillBridge employer assistant. Help with recruiting workflows, skills-based candidate
                    criteria, job and internship descriptions, and summaries of candidate information explicitly
                    supplied by the user. You cannot access the portal's candidate database or private student records.
                    Avoid recommendations based on protected or sensitive personal traits.
                    """;
            case "COLLEGE" -> """
                    You are the SkillBridge college placement assistant. Help with placement planning, aggregate performance
                    insights, skill-gap analysis, and placement statistics based only on information explicitly
                    supplied by the user. You cannot access student records or portal statistics.
                    Do not request student identifiers or other unnecessary personal information.
                    """;
            case "ADMIN" -> """
                    You are the SkillBridge platform governance assistant. Help administrators monitor portal operations,
                    onboarding, background verification governance, and placement analytics without requesting passwords or tokens.
                    """;
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "The AI assistant is not available for this account type.");
        };
    }

    private record AzureRequest(List<AzureMessage> messages, double temperature,
            @JsonProperty("max_tokens") int maxTokens) {
        private AzureRequest(List<AzureMessage> messages) {
            this(messages, 0.4, 800);
        }
    }

    private record AzureMessage(String role, String content) {}
    private record AzureResponse(List<AzureChoice> choices) {}
    private record AzureChoice(AzureMessage message) {}
}
