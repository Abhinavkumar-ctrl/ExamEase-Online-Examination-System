package com.examease.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class ResultDtos {

    private ResultDtos() {}

    public record ResultResponse(
        Long resultId,
        Long attemptId,
        Long examId,
        String examTitle,
        Long studentId,
        String studentName,
        String studentEmail,
        BigDecimal scoreObtained,
        BigDecimal totalMarks,
        BigDecimal percentage,
        int correctCount,
        int wrongCount,
        int unansweredCount,
        String grade,
        String attemptStatus,
        LocalDateTime evaluatedAt
    ) {}

    public record LeaderboardEntryDto(
        int rank,
        Long studentId,
        String studentName,
        long examsTaken,
        BigDecimal totalScore,
        BigDecimal totalPossible,
        BigDecimal averagePercentage,
        String topGrade
    ) {}

    public record PlatformInfoDto(
        String platformName,
        String tagline,
        String supportEmail,
        String announcement,
        LocalDateTime updatedAt
    ) {}

    public record UpdatePlatformInfoRequest(
        @NotBlank(message = "Platform name is required")
        @Size(max = 120)
        String platformName,

        @NotBlank(message = "Tagline is required")
        @Size(max = 255)
        String tagline,

        @NotBlank(message = "Support email is required")
        @Email(message = "Enter a valid support email")
        @Size(max = 160)
        String supportEmail,

        @Size(max = 1000)
        String announcement
    ) {}
}
