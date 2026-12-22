package com.examease.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class ExamDtos {

    private ExamDtos() {}

    public record ExamRequest(
        @NotBlank(message = "Exam title is required")
        @Size(min = 3, max = 180, message = "Title must be between 3 and 180 characters")
        String title,

        @Size(max = 2000, message = "Description is too long")
        String description,

        @Size(max = 4000, message = "Instructions are too long")
        String instructions,

        @NotNull(message = "Duration is required")
        @Min(value = 1, message = "Duration must be at least 1 minute")
        @Max(value = 360, message = "Duration cannot exceed 360 minutes")
        Integer durationMinutes,

        @NotNull(message = "Start time is required")
        LocalDateTime startTime,

        @NotNull(message = "End time is required")
        LocalDateTime endTime,

        Boolean published
    ) {}

    public record AvailabilityRequest(
        @NotNull(message = "Published flag is required")
        Boolean published
    ) {}

    public record ExamResponse(
        Long id,
        String title,
        String description,
        String instructions,
        Integer durationMinutes,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BigDecimal totalMarks,
        boolean published,
        int questionCount,
        long attemptCount,
        Long teacherId,
        String teacherName,
        String windowStatus, // UPCOMING, LIVE, ENDED
        String studentAttemptStatus, // null, IN_PROGRESS, SUBMITTED, EXPIRED
        Long studentAttemptId,
        LocalDateTime createdAt
    ) {}
}
