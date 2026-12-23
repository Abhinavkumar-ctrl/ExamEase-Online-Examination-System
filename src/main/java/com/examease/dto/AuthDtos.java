package com.examease.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        @Size(max = 160)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be at least 8 characters")
        String password,

        String role // "STUDENT" or "TEACHER" (defaults to STUDENT)
    ) {}

    public record LoginRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        String password
    ) {}

    public record UserDto(
        Long id,
        String fullName,
        String email,
        boolean active,
        List<String> roles,
        LocalDateTime createdAt
    ) {}

    public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName
    ) {}

    public record ChangePasswordRequest(
        @NotBlank(message = "Current password is required")
        String currentPassword,

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 72, message = "New password must be at least 8 characters")
        String newPassword
    ) {}

    public record UpdateStatusRequest(
        @NotNull(message = "Active status is required")
        Boolean active
    ) {}

    public record AdminStatsDto(
        long totalUsers,
        long totalStudents,
        long totalTeachers,
        long activeUsers,
        long totalExams,
        long publishedExams,
        long totalAttempts,
        long submittedAttempts,
        BigDecimal averagePercentage
    ) {}
}
