package com.examease;

import com.examease.dto.QuestionDtos.OptionRequest;
import com.examease.dto.QuestionDtos.QuestionRequest;
import com.examease.dto.QuestionDtos.QuestionResponse;
import com.examease.dto.QuestionDtos.StudentQuestionDto;
import com.examease.entity.Exam;
import com.examease.entity.Option;
import com.examease.entity.Question;
import com.examease.exception.BadRequestException;
import com.examease.repository.QuestionRepository;
import com.examease.service.ExamService;
import com.examease.service.QuestionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTest {

    @Mock private QuestionRepository questionRepository;
    @Mock private ExamService examService;

    @InjectMocks private QuestionService questionService;

    @Test
    void addQuestion_validMcqSavesAndRecalculatesTotalMarks() {
        Exam exam = new Exam();
        exam.setId(1L);

        QuestionRequest req = new QuestionRequest(
            "What does CI stand for?",
            new BigDecimal("2.00"),
            1,
            List.of(
                new OptionRequest("Continuous Integration", true),
                new OptionRequest("Code Injection", false),
                new OptionRequest("Cloud Index", false)
            )
        );

        when(examService.getOwnedExam(1L, 7L)).thenReturn(exam);
        when(questionRepository.save(any(Question.class))).thenAnswer(inv -> {
            Question q = inv.getArgument(0);
            q.setId(21L);
            return q;
        });

        QuestionResponse res = questionService.addQuestion(1L, req, 7L);

        assertEquals(21L, res.id());
        assertEquals(3, res.options().size());
        verify(examService).recalculateTotalMarks(exam);
    }

    @Test
    void addQuestion_multipleCorrectOptions_throwsBadRequest() {
        Exam exam = new Exam();
        exam.setId(1L);
        when(examService.getOwnedExam(1L, 7L)).thenReturn(exam);

        QuestionRequest req = new QuestionRequest(
            "Bad MCQ?",
            new BigDecimal("2.00"),
            1,
            List.of(
                new OptionRequest("Opt A", true),
                new OptionRequest("Opt B", true)
            )
        );

        assertThrows(BadRequestException.class, () -> questionService.addQuestion(1L, req, 7L));
        verify(questionRepository, never()).save(any());
    }

    @Test
    void toStudentDto_neverExposesCorrectAnswerField() {
        Question q = new Question();
        q.setId(11L);
        q.setQuestionText("Which tool handles containers?");
        q.setMarks(new BigDecimal("2.00"));
        q.setDisplayOrder(1);

        Option correct = new Option();
        correct.setId(101L);
        correct.setOptionText("Docker");
        correct.setCorrect(true);
        q.getOptions().add(correct);

        StudentQuestionDto dto = questionService.toStudentDto(q);
        assertEquals(1, dto.options().size());
        assertEquals("Docker", dto.options().get(0).optionText());
        assertEquals(0, java.util.Arrays.stream(dto.options().get(0).getClass().getDeclaredFields())
            .filter(f -> f.getName().toLowerCase().contains("correct")).count());
    }
}
