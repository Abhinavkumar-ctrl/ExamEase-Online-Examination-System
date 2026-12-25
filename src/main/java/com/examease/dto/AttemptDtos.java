package com.examease.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class AttemptDtos {

    private AttemptDtos() {}

    public record StartAttemptRequest(
        String accessCode
    ) {}

    public record SubmitAnswerItem(
        @NotNull(message = "Question ID is required")
        Long questionId,
        Long selectedOptionId
    ) {}

    public record SubmitAttemptRequest(
        @Valid
        List<SubmitAnswerItem> answers
    ) {}

    public record SavedAnswerDto(
        Long questionId,
        Long selectedOptionId
    ) {}

    public record FlagQuestionRequest(
        @NotNull(message = "Flagged status is required")
        Boolean flagged
    ) {}

    public record FlagQuestionResponse(
        Long attemptId,
        Long questionId,
        boolean flagged,
        int flaggedCount
    ) {}

    public record FlaggedQuestionsResponse(
        Long attemptId,
        List<Long> flaggedQuestionIds,
        int flaggedCount
    ) {}

    public record AttemptViewResponse(
        Long attemptId,
        Long examId,
        String examTitle,
        String instructions,
        Integer durationMinutes,
        BigDecimal totalMarks,
        LocalDateTime startedAt,
        LocalDateTime deadlineAt,
        long remainingSeconds,
        String status,
        List<QuestionDtos.StudentQuestionDto> questions,
        List<SavedAnswerDto> savedAnswers,
        List<Long> flaggedQuestionIds
    ) {}

    public record AttemptSummaryDto(
        Long attemptId,
        Long examId,
        String examTitle,
        Long studentId,
        String studentName,
        String studentEmail,
        LocalDateTime startedAt,
        LocalDateTime submittedAt,
        String status,
        BigDecimal scoreObtained,
        BigDecimal totalMarks,
        BigDecimal percentage,
        String grade
    ) {}
}
