package com.portal.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class InnovationDtos {
    private InnovationDtos() {}

    // Phase 1
    public record SkillProofRequest(@NotBlank String skillName, @NotBlank String proofType,
            @NotBlank String title, @Size(max = 500) String evidenceUrl, @NotBlank @Size(max = 1500) String description) {}
    public record SkillProofReviewRequest(@NotBlank String status, @Size(max = 600) String feedback) {}
    public record RepairPlanCreateRequest(@NotBlank String skillName) {}
    public record RepairTaskToggleRequest(@Min(0) @Max(10) Integer taskIndex, Boolean reassessed) {}

    // Phase 2
    public record TeamCreateRequest(@NotBlank String teamName, @NotBlank String projectTopic,
            String neededRoles, List<Long> inviteeStudentIds) {}
    public record TeamInviteResponseRequest(@NotBlank String status) {} // ACCEPTED / REJECTED
    public record ChallengeCreateRequest(@NotBlank String title, @NotBlank String domain,
            @NotBlank String requiredSkills, @NotBlank @Size(max = 2000) String problemStatement,
            @NotNull @FutureOrPresent LocalDate deadline, String prizeOrReward) {}
    public record ChallengeSubmitRequest(@NotBlank String teamOrSoloName, @NotBlank @Size(max = 2000) String solutionSummary,
            @Size(max = 500) String repoOrDemoUrl) {}
    public record ChallengeEvaluateRequest(@NotNull @Min(0) @Max(100) Integer score,
            @NotBlank String status, @Size(max = 600) String feedback) {}
    public record InterviewSimStartRequest(@NotBlank String targetRole, @NotBlank String category,
            String companyFocus, List<String> answers) {}

    // Phase 3
    public record MilestoneSubmitRequest(@NotNull Long applicationId, @NotNull @Min(1) @Max(52) Integer weekNumber,
            @NotBlank String title, @NotBlank @Size(max = 1500) String reportText, String artifactUrl) {}
    public record MilestoneAssignRequest(@NotNull Long studentId, Long applicationId,
            @NotNull @Min(1) @Max(52) Integer weekNumber, @NotBlank String title, @NotBlank @Size(max = 1000) String mentorTask) {}
    public record MilestoneReviewRequest(@NotBlank String status, @Min(0) @Max(100) Integer rating,
            @Size(max = 1000) String feedback) {}
    public record ReverseMentoringRequest(@NotBlank String topic, @NotBlank String direction,
            @NotNull LocalDateTime scheduledAt, @Size(max = 1000) String notes, Long targetUserId) {}
    public record ReverseMentoringFeedbackRequest(@NotBlank String status, @Size(max = 1000) String feedback) {}
    public record MarketplaceProposalRequest(@NotBlank String proposalType, @NotBlank String title,
            @NotBlank String domain, @NotBlank @Size(max = 2000) String summary, String requiredSupport) {}
    public record MarketplaceCollabRequest(@NotNull Long proposalId, @NotBlank String requestType,
            @NotBlank @Size(max = 1000) String message) {}
    public record MarketplaceDecisionRequest(@NotBlank String status) {}
}
