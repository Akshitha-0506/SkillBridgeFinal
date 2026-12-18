package com.portal.controller;

import com.portal.dto.InnovationDtos.*;
import com.portal.service.ArenaAndTwinService;
import com.portal.service.CollaborationService;
import com.portal.service.JwtService;
import com.portal.service.SkillIntelligenceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/innovation")
public class InnovationController {
    private final SkillIntelligenceService skillIntel;
    private final ArenaAndTwinService arenaTwin;
    private final CollaborationService collab;

    public InnovationController(SkillIntelligenceService skillIntel,
            ArenaAndTwinService arenaTwin, CollaborationService collab) {
        this.skillIntel = skillIntel;
        this.arenaTwin = arenaTwin;
        this.collab = collab;
    }

    // ---------- Phase 1: Skill DNA, Proof Verification, Gap Repair, Opportunity Radar ----------
    @GetMapping("/skill-dna")
    public Map<String, Object> skillDna(Authentication auth) {
        requireRole(auth, "STUDENT");
        return skillIntel.skillDna(identity(auth).userId());
    }

    @GetMapping("/skill-proofs")
    public List<Map<String, Object>> listSkillProofs(Authentication auth) {
        return skillIntel.listSkillProofs(identity(auth).userId());
    }

    @PostMapping("/skill-proofs")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> submitSkillProof(Authentication auth, @Valid @RequestBody SkillProofRequest request) {
        requireRole(auth, "STUDENT");
        return skillIntel.submitSkillProof(identity(auth).userId(), request);
    }

    @PatchMapping("/skill-proofs/{id}/review")
    public Map<String, Object> reviewSkillProof(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody SkillProofReviewRequest request) {
        requireOneOf(auth, "COLLEGE", "COMPANY");
        return skillIntel.reviewSkillProof(identity(auth).userId(), id, request);
    }

    @GetMapping("/skill-repair")
    public List<Map<String, Object>> listRepairPlans(Authentication auth,
            @RequestParam(defaultValue = "true") boolean autoGenerate) {
        requireRole(auth, "STUDENT");
        return skillIntel.generateAndListRepairPlans(identity(auth).userId(), autoGenerate);
    }

    @PostMapping("/skill-repair")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createRepairPlan(Authentication auth, @Valid @RequestBody RepairPlanCreateRequest request) {
        requireRole(auth, "STUDENT");
        return skillIntel.createRepairPlan(identity(auth).userId(), request);
    }

    @PatchMapping("/skill-repair/{id}")
    public Map<String, Object> toggleRepairTask(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody RepairTaskToggleRequest request) {
        requireRole(auth, "STUDENT");
        return skillIntel.toggleRepairTask(identity(auth).userId(), id, request);
    }

    @GetMapping("/opportunity-radar")
    public Map<String, Object> opportunityRadar(Authentication auth,
            @RequestParam(required = false) String interests,
            @RequestParam(required = false) String location) {
        requireRole(auth, "STUDENT");
        return skillIntel.opportunityRadar(identity(auth).userId(), interests, location);
    }

    // ---------- Phase 2: Digital Twin, Challenge Arena, AI Team Formation, Interview Simulator ----------
    @GetMapping("/digital-twin")
    public Map<String, Object> digitalTwin(Authentication auth, @RequestParam(required = false) String career) {
        requireRole(auth, "STUDENT");
        return arenaTwin.careerDigitalTwin(identity(auth).userId(), career);
    }

    @GetMapping("/challenges")
    public List<Map<String, Object>> listChallenges(Authentication auth) {
        return arenaTwin.listChallenges(identity(auth).userId());
    }

    @PostMapping("/challenges")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createChallenge(Authentication auth, @Valid @RequestBody ChallengeCreateRequest request) {
        requireRole(auth, "COMPANY");
        return arenaTwin.createChallenge(identity(auth).userId(), request);
    }

    @PostMapping("/challenges/{id}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> submitChallenge(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody ChallengeSubmitRequest request) {
        requireRole(auth, "STUDENT");
        return arenaTwin.submitChallenge(identity(auth).userId(), id, request);
    }

    @PatchMapping("/challenges/submissions/{id}/evaluate")
    public Map<String, Object> evaluateSubmission(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody ChallengeEvaluateRequest request) {
        requireRole(auth, "COMPANY");
        return arenaTwin.evaluateSubmission(identity(auth).userId(), id, request);
    }

    @GetMapping("/teams/recommendations")
    public Map<String, Object> teamRecommendations(Authentication auth) {
        requireRole(auth, "STUDENT");
        return arenaTwin.teamRecommendations(identity(auth).userId());
    }

    @GetMapping("/teams")
    public Map<String, Object> listTeams(Authentication auth) {
        requireRole(auth, "STUDENT");
        return arenaTwin.listTeamsAndInvitations(identity(auth).userId());
    }

    @PostMapping("/teams")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createTeam(Authentication auth, @Valid @RequestBody TeamCreateRequest request) {
        requireRole(auth, "STUDENT");
        return arenaTwin.createTeam(identity(auth).userId(), request);
    }

    @PatchMapping("/teams/invitations/{id}")
    public Map<String, Object> respondInvitation(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody TeamInviteResponseRequest request) {
        requireRole(auth, "STUDENT");
        return arenaTwin.respondInvitation(identity(auth).userId(), id, request);
    }

    @GetMapping("/interview-sim/questions")
    public Map<String, Object> interviewQuestions(Authentication auth,
            @RequestParam(defaultValue = "Software Engineer") String targetRole,
            @RequestParam(defaultValue = "TECHNICAL") String category,
            @RequestParam(required = false) String companyFocus) {
        requireRole(auth, "STUDENT");
        return arenaTwin.interviewQuestionPack(targetRole, category, companyFocus);
    }

    @PostMapping("/interview-sim/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> submitInterviewSim(Authentication auth, @Valid @RequestBody InterviewSimStartRequest request) {
        requireRole(auth, "STUDENT");
        return arenaTwin.submitInterviewPractice(identity(auth).userId(), request);
    }

    @GetMapping("/interview-sim/history")
    public List<Map<String, Object>> interviewHistory(Authentication auth) {
        requireRole(auth, "STUDENT");
        return arenaTwin.listInterviewHistory(identity(auth).userId());
    }

    // ---------- Phase 3: Lifetime Skill Passport, Internship Reality Tracker, Reverse Mentorship, Marketplace ----------
    @GetMapping("/passport")
    public Map<String, Object> passport(Authentication auth) {
        requireRole(auth, "STUDENT");
        return collab.lifetimePassport(identity(auth).userId());
    }

    @GetMapping("/passport/share/{token}")
    public Map<String, Object> publicPassport(@PathVariable String token) {
        return collab.publicPassport(token);
    }

    @GetMapping("/milestones")
    public Map<String, Object> listMilestones(Authentication auth) {
        identity(auth);
        return collab.listMilestonesAndReport(identity(auth).userId());
    }

    @PostMapping("/milestones/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> submitMilestone(Authentication auth, @Valid @RequestBody MilestoneSubmitRequest request) {
        requireRole(auth, "STUDENT");
        return collab.submitMilestone(identity(auth).userId(), request);
    }

    @PostMapping("/milestones/assign")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> assignMilestone(Authentication auth, @Valid @RequestBody MilestoneAssignRequest request) {
        requireRole(auth, "COMPANY");
        return collab.assignMilestone(identity(auth).userId(), request);
    }

    @PatchMapping("/milestones/{id}/review")
    public Map<String, Object> reviewMilestone(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody MilestoneReviewRequest request) {
        requireRole(auth, "COMPANY");
        return collab.reviewMilestone(identity(auth).userId(), id, request);
    }

    @GetMapping("/reverse-mentoring")
    public List<Map<String, Object>> listReverseMentoring(Authentication auth) {
        identity(auth);
        return collab.listReverseMentoring();
    }

    @PostMapping("/reverse-mentoring")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> scheduleReverseMentoring(Authentication auth, @Valid @RequestBody ReverseMentoringRequest request) {
        return collab.scheduleReverseMentoring(identity(auth).userId(), request);
    }

    @PatchMapping("/reverse-mentoring/{id}")
    public Map<String, Object> completeReverseMentoring(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody ReverseMentoringFeedbackRequest request) {
        return collab.completeReverseMentoring(identity(auth).userId(), id, request);
    }

    @GetMapping("/marketplace")
    public Map<String, Object> listMarketplace(Authentication auth) {
        return collab.listMarketplace(identity(auth).userId());
    }

    @PostMapping("/marketplace/proposals")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createProposal(Authentication auth, @Valid @RequestBody MarketplaceProposalRequest request) {
        requireRole(auth, "COLLEGE");
        return collab.createProposal(identity(auth).userId(), request);
    }

    @PostMapping("/marketplace/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> requestCollaboration(Authentication auth, @Valid @RequestBody MarketplaceCollabRequest request) {
        requireRole(auth, "COMPANY");
        return collab.requestCollaboration(identity(auth).userId(), request);
    }

    @PatchMapping("/marketplace/requests/{id}")
    public Map<String, Object> decideCollaboration(Authentication auth, @PathVariable Long id,
            @Valid @RequestBody MarketplaceDecisionRequest request) {
        requireRole(auth, "COLLEGE");
        return collab.decideCollaboration(identity(auth).userId(), id, request);
    }

    // ---------- Phase 4: Smart Curriculum Alert, Demand Predictor, Skill Refresh Alert ----------
    @GetMapping("/curriculum-demand")
    public Map<String, Object> curriculumAndDemand(Authentication auth) {
        identity(auth);
        return collab.curriculumAndDemandInsights(identity(auth).userId());
    }

    @PostMapping("/skill-refresh/check")
    public Map<String, Object> checkSkillRefresh(Authentication auth) {
        requireRole(auth, "STUDENT");
        return collab.checkSkillRefreshAlerts(identity(auth).userId());
    }

    protected static JwtService.Identity identity(Authentication auth) {
        if (auth == null || !(auth.getPrincipal() instanceof JwtService.Identity current)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue");
        }
        return current;
    }

    protected static void requireRole(Authentication auth, String role) {
        if (!identity(auth).role().equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This action is not available for your account type");
        }
    }

    protected static void requireOneOf(Authentication auth, String a, String b) {
        String r = identity(auth).role();
        if (!r.equals(a) && !r.equals(b)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This action is not available for your account type");
        }
    }
}
