package com.autocare360.dto;

import com.autocare360.enums.MechanicSpecialization;
import com.autocare360.enums.Role;
import jakarta.validation.constraints.*;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Pattern(regexp = "^[+]?[0-9\\s-]{7,20}$", message = "Invalid mobile number") String mobileNumber,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank String confirmPassword,
            @AssertTrue(message = "You must accept the terms and conditions") boolean termsAccepted
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password,
            Role expectedRole
    ) {}

    public record AuthResponse(
            String accessToken,
            long expiresInMs,
            UserResponse user
    ) {}

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            String mobileNumber,
            Role role,
            boolean active,
            String address,
            Instant createdAt,
            MechanicSummary mechanicProfile
    ) {}

    public record MechanicSummary(
            Long id,
            String employeeId,
            MechanicSpecialization specialization,
            int experienceYears,
            boolean available,
            int maxActiveJobs
    ) {}

    public record UpdateProfileRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Pattern(regexp = "^[+]?[0-9\\s-]{7,20}$", message = "Invalid mobile number") String mobileNumber,
            @Size(max = 300) String address
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 100) String newPassword,
            @NotBlank String confirmPassword
    ) {}

    public record CreateStaffRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Pattern(regexp = "^[+]?[0-9\\s-]{7,20}$", message = "Invalid mobile number") String mobileNumber,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull Role role,
            @Size(max = 300) String address,
            // Mechanic-specific fields (required when role == MECHANIC)
            String employeeId,
            MechanicSpecialization specialization,
            Integer experienceYears,
            Integer maxActiveJobs
    ) {}

    public record UpdateUserStatusRequest(
            @NotNull Boolean active
    ) {}
}
