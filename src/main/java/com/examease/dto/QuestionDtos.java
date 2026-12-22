package com.examease.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public final class QuestionDtos {

    private QuestionDtos() {}

    public record OptionRequest(
        @NotBlank(message = "Option text is required")
        @Size(max = 500, message = "Option text cannot exceed 500 characters")
        String optionText,

        boolean correct
    ) {}

    public record OptionResponse(
        Long id,
        String optionText,
        boolean correct
    ) {}

    /**
     * Sanitized option DTO sent to STUDENTS before submission.
     * Intentionally omits 'correct' so answers are NEVER leaked.
     */
    public record StudentOptionDto(
        Long id,
        String optionText
    ) {}

    public record QuestionRequest(
        @NotBlank(message = "Question text is required")
        @Size(max = 3000, message = "Question text is too long")
        String questionText,

        @NotNull(message = "Marks are required")
        @DecimalMin(value = "0.5", message = "Marks must be at least 0.5")
        @DecimalMax(value = "100.0", message = "Marks cannot exceed 100")
        BigDecimal marks,

        @Min(value = 1, message = "Display order must be positive")
        Integer displayOrder,

        @NotEmpty(message = "At least two options are required")
        @Size(min = 2, max = 6, message = "Each question must have between 2 and 6 options")
        @Valid
        List<OptionRequest> options
    ) {}

    public record QuestionResponse(
        Long id,
        Long examId,
        String questionText,
        BigDecimal marks,
        Integer displayOrder,
        List<OptionResponse> options
    ) {}

    public record StudentQuestionDto(
        Long id,
        String questionText,
        BigDecimal marks,
        Integer displayOrder,
        List<StudentOptionDto> options
    ) {}
}
