package com.portal.dto;

import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password, @NotBlank String role) {}
    public record CollegeRegistration(@NotBlank String collegeName, @NotBlank String collegeId,
            @NotBlank String universityName, @NotBlank String address, @NotBlank @Email String email,
            @NotBlank @Size(min = 10, max = 30) String contactNumber, @NotBlank @Size(min = 8) String password) {}
    public record StudentRegistration(@NotBlank String fullName, @NotBlank String rollNumber,
            @NotBlank String collegeName, @NotBlank String branch, @NotNull @Min(1) @Max(8) Integer yearOfStudy,
            @NotBlank @Email String email, @NotBlank @Size(min = 10, max = 30) String phoneNumber,
            @NotBlank @Size(min = 8) String password) {}
    public record CompanyRegistration(@NotBlank String companyName, @NotBlank String industryType,
            String website, @NotBlank String location, @NotBlank @Email String email,
            @NotBlank @Size(min = 10, max = 30) String contactNumber, @NotBlank @Size(min = 8) String password) {}
    public record AuthResponse(String token, Long userId, String email, String role, String displayName) {}
}
