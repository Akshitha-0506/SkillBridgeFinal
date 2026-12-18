package com.portal.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.portal.dto.PortalDtos.*;
import com.portal.entity.*;
import com.portal.repository.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CareerIntelligenceServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final StudentRepository students = mock(StudentRepository.class);
    private final CollegeRepository colleges = mock(CollegeRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final StudentSkillRepository studentSkills = mock(StudentSkillRepository.class);
    private final CompanyRequiredSkillRepository requiredSkills = mock(CompanyRequiredSkillRepository.class);
    private final InternshipRepository internships = mock(InternshipRepository.class);
    private final PlacementRepository placements = mock(PlacementRepository.class);
    private final ApplicationRepository applications = mock(ApplicationRepository.class);
    private final ResumeAnalysisRepository resumeAnalyses = mock(ResumeAnalysisRepository.class);
    private final AssessmentAttemptRepository assessmentAttempts = mock(AssessmentAttemptRepository.class);
    private final TrackedExternalJobRepository trackedJobs = mock(TrackedExternalJobRepository.class);
    private final PortalService portalService = mock(PortalService.class);

    private CareerIntelligenceService service() {
        return new CareerIntelligenceService(users, students, colleges, companies, studentSkills,
                requiredSkills, internships, placements, applications, resumeAnalyses,
                assessmentAttempts, trackedJobs, portalService);
    }

    private Student sampleStudent() {
        User user = new User(); user.id = 10L; user.role = "STUDENT"; user.email = "s@example.com";
        Student s = new Student(); s.id = 5L; s.user = user; s.fullName = "Aarav Sharma";
        s.branch = "Computer Science Engineering"; s.cgpa = new BigDecimal("8.60");
        s.attendancePercentage = new BigDecimal("90.00"); s.placementStatus = "AVAILABLE";
        return s;
    }

    @Test
    void personalizedSkillRecommendationsPrioritizeMissingRequiredSkills() {
        Student s = sampleStudent();
        when(students.findByUser_Id(10L)).thenReturn(Optional.of(s));
        Skill java = new Skill(); java.name = "Java"; java.category = "TECHNICAL";
        Skill spring = new Skill(); spring.name = "Spring Boot"; spring.category = "TECHNICAL";
        StudentSkill owned = new StudentSkill(); owned.student = s; owned.skill = java; owned.proficiency = "INTERMEDIATE";
        CompanyRequiredSkill req1 = new CompanyRequiredSkill(); req1.skill = java;
        CompanyRequiredSkill req2 = new CompanyRequiredSkill(); req2.skill = spring;
        when(studentSkills.findByStudent_Id(5L)).thenReturn(List.of(owned));
        when(requiredSkills.findAll()).thenReturn(List.of(req1, req2));
        when(placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(any())).thenReturn(List.of());
        when(internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(any())).thenReturn(List.of());

        Map<String, Object> result = service().skillRecommendations(10L);

        assertEquals(50, result.get("currentMatchPercentage"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> recs = (List<Map<String, Object>>) result.get("recommendations");
        assertFalse(recs.isEmpty());
        assertEquals("Spring Boot", recs.get(0).get("skill"));
    }

    @Test
    void resumeAnalysisScoresSectionsAndExtractsSkills() {
        Student s = sampleStudent();
        when(students.findByUser_Id(10L)).thenReturn(Optional.of(s));
        when(requiredSkills.findAll()).thenReturn(List.of());
        when(placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(any())).thenReturn(List.of());
        when(internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(any())).thenReturn(List.of());
        when(resumeAnalyses.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> res = service().analyzeResume(10L, new ResumeAnalyzeRequest(
                "resume.txt", "Java Developer",
                "Aarav Sharma | aarav@example.com | 9876543210\nEducation: B.Tech CS CGPA 8.6\n"
                        + "Skills: Java, Spring Boot, SQL, Git\nProjects: Built portal improving speed by 40% for 200 users.\n"
                        + "Experience: Software Intern\nCertifications: Java Foundations",
                null));

        assertTrue((Integer) res.get("atsScore") >= 75);
        @SuppressWarnings("unchecked")
        List<String> extracted = (List<String>) res.get("extractedSkills");
        assertTrue(extracted.contains("Java"));
        assertTrue(extracted.contains("Spring Boot"));
        verify(portalService).pushNotification(eq(s.user), contains("Resume analysis complete"));
    }

    @Test
    void codingAssessmentGradesMcqAndCodeSubmission() {
        Student s = sampleStudent();
        when(students.findByUser_Id(10L)).thenReturn(Optional.of(s));
        when(assessmentAttempts.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> res = service().submitAssessment(10L, "coding-dsa", new AssessmentSubmitRequest(
                Map.of("q1", "C", "q2", "B", "q3", "B"),
                "function twoSum(nums, target) { const m = new Map(); for (let i=0;i<nums.length;i++){ return [0,1]; } }"));

        assertTrue((Boolean) res.get("codingPassed"));
        @SuppressWarnings("unchecked")
        Map<String, Object> attempt = (Map<String, Object>) res.get("attempt");
        assertEquals(100, attempt.get("percentage"));
        assertEquals(true, attempt.get("passed"));
    }

    @Test
    void externalJobsComputeMatchAndTrackApplication() {
        Student s = sampleStudent();
        when(students.findByUser_Id(10L)).thenReturn(Optional.of(s));
        Skill java = new Skill(); java.name = "Java"; java.category = "TECHNICAL";
        StudentSkill owned = new StudentSkill(); owned.student = s; owned.skill = java;
        when(studentSkills.findByStudent_Id(5L)).thenReturn(List.of(owned));
        when(trackedJobs.findByStudent_IdOrderByTrackedAtDesc(5L)).thenReturn(List.of());
        when(trackedJobs.findByStudent_IdAndExternalId(5L, "LN-901")).thenReturn(Optional.empty());
        when(trackedJobs.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> feed = service().listExternalJobs(10L, "LinkedIn", null, null);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> jobs = (List<Map<String, Object>>) feed.get("jobs");
        assertFalse(jobs.isEmpty());

        Map<String, Object> tracked = service().trackExternalJob(10L, new TrackExternalJobRequest(
                "LN-901", "LinkedIn", "Associate Software Engineer", "Infosys", "Hyderabad", "Job",
                "https://www.linkedin.com", "APPLIED_EXTERNAL"));
        assertEquals("LinkedIn", tracked.get("portalName"));
        verify(portalService).pushNotification(eq(s.user), contains("Tracked external LinkedIn role"));
    }

    @Test
    void placementAnalyticsComputesFunnelAndBranches() {
        User u = new User(); u.id = 20L; u.role = "COLLEGE";
        College col = new College(); col.id = 1L; col.user = u; col.collegeName = "Northstar";
        Student s = sampleStudent(); s.placementStatus = "PLACED";
        Application app = new Application(); app.id = 1L; app.student = s; app.status = "SELECTED";
        when(users.findById(20L)).thenReturn(Optional.of(u));
        when(colleges.findByUser_Id(20L)).thenReturn(Optional.of(col));
        when(students.findByCollegeNameContainingIgnoreCase("Northstar")).thenReturn(List.of(s));
        when(applications.findAll()).thenReturn(List.of(app));
        when(placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(any())).thenReturn(List.of());
        when(internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(any())).thenReturn(List.of());
        when(requiredSkills.findAll()).thenReturn(List.of());
        when(studentSkills.findByStudent_Id(5L)).thenReturn(List.of());
        when(assessmentAttempts.findAll()).thenReturn(List.of());

        Map<String, Object> analytics = service().placementAnalytics(20L);
        @SuppressWarnings("unchecked")
        Map<String, Object> overview = (Map<String, Object>) analytics.get("overview");
        assertEquals(100.0, overview.get("placementRate"));
        assertEquals(1, overview.get("totalApplications"));
    }
}
