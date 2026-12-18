package com.portal.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public final class PortalDtos {
    private PortalDtos() {}
    public record SkillRequest(@NotBlank String name, @NotBlank String category, String proficiency) {}
    public record DepartmentRequest(@NotBlank String name, String description) {}
    public record InternshipRequest(@NotBlank String title, @NotBlank String requiredSkills,
            @NotBlank String duration, @NotBlank String eligibility, @NotBlank String description,
            @NotNull @FutureOrPresent LocalDate deadline,
            @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal minCgpa,
            @Size(max = 100) String stipend) {}
    public record PlacementRequest(@NotBlank String title, @NotBlank String requiredSkills,
            @NotBlank String qualification, @NotBlank String eligibleBranches, @NotBlank String salaryPackage,
            @NotBlank String location, @NotNull @FutureOrPresent LocalDate deadline, @NotBlank String description,
            @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal minCgpa,
            @Min(0) @Max(20) Integer maxBacklogs,
            @Min(2020) @Max(2035) Integer graduationYear) {}
    public record ApplyRequest(@NotBlank String opportunityType, @NotNull Long opportunityId) {}
    public record StatusRequest(@NotBlank String status) {}
    public record ResumeAnalyzeRequest(String fileName, String targetRole,
            @Size(max = 30000) String resumeText, String fileBase64) {}
    public record AssessmentSubmitRequest(Map<String, String> answers, String codeSubmission) {}
    public record TrackExternalJobRequest(@NotBlank String externalId, @NotBlank String portalName,
            @NotBlank String title, @NotBlank String companyName, String location,
            String jobType, String applyUrl, String status) {}
    public record SkillVerifyRequest(@NotBlank String skillName, Map<String, String> answers) {}

    public record FacultyRequest(@NotBlank String name, @NotBlank @Email String email,
            @NotBlank String department, String designation, String specialization, Boolean mentor) {}
    public record VerificationRequest(@NotBlank String status, @Size(max = 500) String notes) {}
    public record AttendanceUpdateRequest(@NotNull Long studentId,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal attendancePercentage,
            LocalDate recordedOn) {}
    public record LeaveSubmitRequest(@NotBlank String requestType, @NotNull LocalDate fromDate,
            @NotNull LocalDate toDate, @NotBlank @Size(max = 500) String reason) {}
    public record LeaveDecisionRequest(@NotBlank String status, @Size(max = 160) String reviewerNote) {}
    public record MentoringRequest(@NotNull Long studentId, @NotBlank String mentorName,
            @NotBlank @Size(max = 1000) String notes, LocalDate sessionDate) {}
    public record AcademicRecordRequest(@NotNull @Min(1) @Max(10) Integer semester,
            @NotNull @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal cgpa,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal attendancePercentage,
            @NotNull @Min(0) @Max(30) Integer backlogs) {}
    public record ProjectRequest(@NotBlank String title, @NotBlank @Size(max = 2000) String summary,
            String technologies, LocalDate completedOn) {}
    public record CertificationRequest(@NotBlank String title, @NotBlank String issuer, LocalDate issuedOn) {}
    public record AchievementRequest(@NotBlank String title, @NotBlank String category,
            String organization, String scoreOrRank, LocalDate achievedOn, @Size(max = 1000) String notes) {}
    public record InterviewRequest(@NotNull Long applicationId, @NotBlank String roundName,
            @NotNull LocalDateTime scheduledAt, @NotBlank String mode, String locationOrLink) {}
    public record InterviewUpdateRequest(@NotBlank String status, @Size(max = 1000) String feedback) {}
    public record BulkImportRequest(@NotBlank String fileName, String csvText, String fileBase64, String defaultPassword) {}
    public record ErpConfigRequest(@NotBlank String providerName, @NotBlank String apiEndpoint, String schedule) {}
    public record SkillClassRequest(@NotBlank String title, @NotBlank String skillName, @NotBlank String category,
            @NotBlank String instructorName, @NotNull LocalDateTime scheduleDate, @NotBlank String duration,
            @NotBlank String mode, @Size(max = 50) String platform, @Size(max = 500) String meetingLinkOrVenue,
            @Size(max = 500) String materialUrl, @Size(max = 500) String recordingUrl,
            @Size(max = 30) String classStatus, @NotBlank @Size(max = 1500) String description,
            @Min(1) @Max(1000) Integer maxSeats) {}

    public record ProfileUpdate(
            @Size(max = 120) String fullName,
            @Size(max = 120) String phoneNumber,
            @Size(max = 120) String department,
            @Size(max = 120) String course,
            @Min(1) @Max(8) Integer yearOfStudy,
            @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal cgpa,
            @Size(max = 2048) String profilePhotoUrl,
            @Size(max = 160) String companyName,
            @Size(max = 160) String industryType,
            @Size(max = 255) String website,
            @Size(max = 500) String location,
            @Size(max = 30) String contactNumber,
            @Size(max = 3000) String description,
            @Size(max = 2048) String logoUrl,
            @Size(max = 500) String address,
            @Size(max = 160) String universityName) {}

    public record AssistantRequest(@NotBlank @Size(max = 2000) String message) {}
    public record AssistantResponse(String answer) {}
    public record BroadcastNotificationRequest(@NotBlank @Size(max = 20) String targetRole,
            @NotBlank @Size(max = 500) String message) {}
}
