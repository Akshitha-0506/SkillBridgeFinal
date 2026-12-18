package com.portal.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.portal.dto.InnovationDtos.*;
import com.portal.entity.*;
import com.portal.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class InnovationServicesTest {
    private final UserRepository users = mock(UserRepository.class);
    private final StudentRepository students = mock(StudentRepository.class);
    private final CollegeRepository colleges = mock(CollegeRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final StudentSkillRepository studentSkills = mock(StudentSkillRepository.class);
    private final CompanyRequiredSkillRepository requiredSkills = mock(CompanyRequiredSkillRepository.class);
    private final AssessmentAttemptRepository assessments = mock(AssessmentAttemptRepository.class);
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final CertificationRepository certifications = mock(CertificationRepository.class);
    private final AchievementRepository achievements = mock(AchievementRepository.class);
    private final MentoringRecordRepository mentoring = mock(MentoringRecordRepository.class);
    private final ApplicationRepository applications = mock(ApplicationRepository.class);
    private final PlacementRepository placements = mock(PlacementRepository.class);
    private final InternshipRepository internships = mock(InternshipRepository.class);
    private final SkillProofRepository skillProofs = mock(SkillProofRepository.class);
    private final SkillRepairPlanRepository repairPlans = mock(SkillRepairPlanRepository.class);
    private final IndustryChallengeRepository challenges = mock(IndustryChallengeRepository.class);
    private final ChallengeSubmissionRepository submissions = mock(ChallengeSubmissionRepository.class);
    private final ProjectTeamRepository teams = mock(ProjectTeamRepository.class);
    private final TeamInvitationRepository invitations = mock(TeamInvitationRepository.class);
    private final InterviewSessionRepository interviewSessions = mock(InterviewSessionRepository.class);
    private final InternshipMilestoneRepository milestones = mock(InternshipMilestoneRepository.class);
    private final ReverseMentoringSessionRepository reverseSessions = mock(ReverseMentoringSessionRepository.class);
    private final MarketplaceProposalRepository proposals = mock(MarketplaceProposalRepository.class);
    private final MarketplaceRequestRepository marketRequests = mock(MarketplaceRequestRepository.class);
    private final PortalService portalService = mock(PortalService.class);

    private Student sampleStudent() {
        User u = new User(); u.id = 10L; u.role = "STUDENT"; u.email = "s@ex.com";
        Student s = new Student(); s.id = 5L; s.user = u; s.fullName = "Aarav";
        s.branch = "Computer Science Engineering"; s.collegeName = "Northstar";
        s.cgpa = new BigDecimal("8.70"); s.batch = 2027; s.activeBacklogs = 0;
        return s;
    }

    @Test
    void skillDnaComputesRadarAndProofReviewVerifiesSkill() {
        Student s = sampleStudent();
        User reviewer = new User(); reviewer.id = 20L; reviewer.role = "COMPANY";
        Company comp = new Company(); comp.id = 3L; comp.user = reviewer; comp.companyName = "TechCo";
        Skill java = new Skill(); java.name = "Java"; java.category = "TECHNICAL";
        StudentSkill ss = new StudentSkill(); ss.student = s; ss.skill = java; ss.proficiency = "ADVANCED";
        SkillProof proof = new SkillProof(); proof.id = 99L; proof.student = s; proof.skillName = "Java";
        proof.proofType = "GITHUB"; proof.title = "REST API"; proof.description = "Spring REST"; proof.status = "VERIFIED";

        when(students.findByUser_Id(10L)).thenReturn(Optional.of(s));
        when(studentSkills.findByStudent_Id(5L)).thenReturn(List.of(ss));
        when(assessments.findByStudent_IdOrderByCompletedAtDesc(5L)).thenReturn(List.of());
        when(projects.findByStudent_IdOrderByCompletedOnDesc(5L)).thenReturn(List.of());
        when(certifications.findByStudent_IdOrderByIssuedOnDesc(5L)).thenReturn(List.of());
        when(skillProofs.findByStudent_IdOrderBySubmittedAtDesc(5L)).thenReturn(List.of(proof));

        SkillIntelligenceService svc = new SkillIntelligenceService(users, students, colleges, companies,
                studentSkills, requiredSkills, assessments, projects, certifications, placements, internships,
                skillProofs, repairPlans, portalService);

        Map<String, Object> dna = svc.skillDna(10L);
        assertEquals(1, dna.get("verifiedProofCount"));
        assertTrue((Integer) dna.get("dnaIndex") > 0);

        when(users.findById(20L)).thenReturn(Optional.of(reviewer));
        when(companies.findByUser_Id(20L)).thenReturn(Optional.of(comp));
        when(skillProofs.findById(99L)).thenReturn(Optional.of(proof));
        when(skillProofs.save(any())).thenAnswer(inv -> inv.getArgument(0));
        Map<String, Object> reviewed = svc.reviewSkillProof(20L, 99L, new SkillProofReviewRequest("VERIFIED", "Great"));
        assertEquals("VERIFIED", reviewed.get("status"));
        verify(portalService).pushNotification(eq(s.user), contains("VERIFIED".toLowerCase()));
    }

    @Test
    void digitalTwinAndInterviewSimulatorWorkEndToEnd() {
        Student s = sampleStudent();
        Skill java = new Skill(); java.name = "Java"; java.category = "TECHNICAL";
        StudentSkill ss = new StudentSkill(); ss.student = s; ss.skill = java;
        when(students.findByUser_Id(10L)).thenReturn(Optional.of(s));
        when(studentSkills.findByStudent_Id(5L)).thenReturn(List.of(ss));
        when(skillProofs.countByStudent_IdAndStatus(5L, "VERIFIED")).thenReturn(1L);
        when(interviewSessions.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ArenaAndTwinService svc = new ArenaAndTwinService(users, students, companies, studentSkills, skillProofs,
                challenges, submissions, teams, invitations, interviewSessions, portalService);

        Map<String, Object> twin = svc.careerDigitalTwin(10L, "Java Developer");
        assertNotNull(twin.get("selected"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> comps = (List<Map<String, Object>>) twin.get("comparisons");
        assertTrue(comps.size() >= 5);

        Map<String, Object> sim = svc.submitInterviewPractice(10L, new InterviewSimStartRequest(
                "Java Developer", "TECHNICAL", "TechCo",
                List.of("Built REST API with validation and pagination.", "Used SQL index and transactions for performance.", "Solved complexity with HashMap.")));
        assertTrue((Integer) sim.get("readinessScore") >= 40);
    }

    @Test
    void marketplaceAndCurriculumAlertsComputeLiveMetrics() {
        User cu = new User(); cu.id = 30L; cu.role = "COLLEGE";
        College col = new College(); col.id = 2L; col.user = cu; col.collegeName = "Northstar";
        User eu = new User(); eu.id = 40L; eu.role = "COMPANY";
        Company comp = new Company(); comp.id = 4L; comp.user = eu; comp.companyName = "CloudCo";
        MarketplaceProposal prop = new MarketplaceProposal(); prop.id = 7L; prop.college = col; prop.title = "Smart Grid";
        prop.proposalType = "RESEARCH"; prop.domain = "IoT"; prop.summary = "Research";
        MarketplaceRequest req = new MarketplaceRequest(); req.id = 8L; req.proposal = prop; req.company = comp;
        req.requestType = "SPONSOR"; req.message = "Sponsoring";

        when(users.findById(30L)).thenReturn(Optional.of(cu));
        when(colleges.findByUser_Id(30L)).thenReturn(Optional.of(col));
        when(students.findByCollegeNameContainingIgnoreCase("Northstar")).thenReturn(List.of(sampleStudent()));
        when(marketRequests.findById(8L)).thenReturn(Optional.of(req));
        when(marketRequests.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(placements.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(any())).thenReturn(List.of());
        when(internships.findByDeadlineGreaterThanEqualOrderByDeadlineAsc(any())).thenReturn(List.of());
        when(challenges.findAll()).thenReturn(List.of());

        CollaborationService svc = new CollaborationService(users, students, colleges, companies, studentSkills,
                requiredSkills, skillProofs, projects, certifications, achievements, assessments, mentoring,
                applications, internships, placements, challenges, submissions, milestones, reverseSessions,
                proposals, marketRequests, portalService);

        Map<String, Object> decided = svc.decideCollaboration(30L, 8L, new MarketplaceDecisionRequest("APPROVED"));
        assertEquals("APPROVED", decided.get("status"));
        Map<String, Object> insights = svc.curriculumAndDemandInsights(30L);
        assertNotNull(insights.get("estimateLabel"));
    }
}
