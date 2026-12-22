package com.examease;

import com.examease.dto.AttemptDtos.AttemptViewResponse;
import com.examease.dto.AttemptDtos.SubmitAnswerItem;
import com.examease.dto.AttemptDtos.SubmitAttemptRequest;
import com.examease.dto.QuestionDtos.StudentOptionDto;
import com.examease.dto.QuestionDtos.StudentQuestionDto;
import com.examease.dto.ResultDtos.ResultResponse;
import com.examease.entity.*;
import com.examease.exception.DuplicateSubmissionException;
import com.examease.repository.*;
import com.examease.service.ExamAttemptService;
import com.examease.service.QuestionService;
import com.examease.service.ResultService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExamAttemptServiceTest {

    @Mock private ExamRepository examRepository;
    @Mock private UserRepository userRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private OptionRepository optionRepository;
    @Mock private ExamAttemptRepository attemptRepository;
    @Mock private StudentAnswerRepository answerRepository;
    @Mock private QuestionService questionService;
    @Mock private ResultService resultService;

    @InjectMocks private ExamAttemptService attemptService;

    @Test
    void startAttempt_returnsSanitizedQuestionsAndDeadline() {
        Exam exam = new Exam();
        exam.setId(1L);
        exam.setTitle("DevOps Quiz");
        exam.setDurationMinutes(20);
        exam.setStartTime(LocalDateTime.now().minusMinutes(10));
        exam.setEndTime(LocalDateTime.now().plusHours(2));
        exam.setPublished(true);
        exam.setTotalMarks(new BigDecimal("4.00"));

        User student = new User();
        student.setId(5L);

        Question q = new Question();
        q.setId(10L);

        when(examRepository.findById(1L)).thenReturn(Optional.of(exam));
        when(attemptRepository.findByStudentIdAndExamId(5L, 1L)).thenReturn(Optional.empty());
        when(questionRepository.findByExamIdOrderByDisplayOrderAscIdAsc(1L)).thenReturn(List.of(q));
        when(userRepository.findById(5L)).thenReturn(Optional.of(student));
        when(attemptRepository.save(any(ExamAttempt.class))).thenAnswer(inv -> {
            ExamAttempt a = inv.getArgument(0);
            a.setId(300L);
            return a;
        });
        when(questionService.toStudentDto(q)).thenReturn(
            new StudentQuestionDto(10L, "Question?", new BigDecimal("2.00"), 1, List.of(new StudentOptionDto(1L, "A")))
        );
        when(answerRepository.findByAttemptId(300L)).thenReturn(List.of());

        AttemptViewResponse res = attemptService.startAttempt(1L, 5L);

        assertEquals(300L, res.attemptId());
        assertEquals("IN_PROGRESS", res.status());
        assertTrue(res.remainingSeconds() > 0);
        assertEquals(1, res.questions().size());
    }

    @Test
    void submitAttempt_alreadySubmitted_throwsDuplicateSubmissionException() {
        User student = new User();
        student.setId(5L);

        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(300L);
        attempt.setStudent(student);
        attempt.setStatus(AttemptStatus.SUBMITTED);

        when(attemptRepository.findById(300L)).thenReturn(Optional.of(attempt));

        assertThrows(DuplicateSubmissionException.class,
            () -> attemptService.submitAttempt(300L, new SubmitAttemptRequest(List.of()), 5L));
        verify(resultService, never()).evaluateAttempt(any());
    }

    @Test
    void submitAttempt_withinDeadline_marksSubmittedAndEvaluates() {
        User student = new User();
        student.setId(5L);
        Exam exam = new Exam();
        exam.setId(1L);
        exam.setTitle("DevOps Quiz");

        Question q = new Question();
        q.setId(10L);
        q.setExam(exam);

        Option opt = new Option();
        opt.setId(101L);
        opt.setQuestion(q);
        opt.setCorrect(true);

        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(300L);
        attempt.setStudent(student);
        attempt.setExam(exam);
        attempt.setStartedAt(LocalDateTime.now().minusMinutes(5));
        attempt.setDeadlineAt(LocalDateTime.now().plusMinutes(15));
        attempt.setStatus(AttemptStatus.IN_PROGRESS);

        Result evalResult = new Result();
        evalResult.setId(900L);
        evalResult.setAttempt(attempt);

        ResultResponse expected = new ResultResponse(
            900L, 300L, 1L, "DevOps Quiz", 5L, "Rohan", "r@e.com",
            new BigDecimal("2.00"), new BigDecimal("2.00"), new BigDecimal("100.00"),
            1, 0, 0, "A+", "SUBMITTED", LocalDateTime.now()
        );

        when(attemptRepository.findById(300L)).thenReturn(Optional.of(attempt));
        when(questionRepository.findById(10L)).thenReturn(Optional.of(q));
        when(optionRepository.findById(101L)).thenReturn(Optional.of(opt));
        when(answerRepository.findByAttemptIdAndQuestionId(300L, 10L)).thenReturn(Optional.empty());
        when(resultService.evaluateAttempt(attempt)).thenReturn(evalResult);
        when(resultService.toResultResponse(evalResult)).thenReturn(expected);

        ResultResponse actual = attemptService.submitAttempt(
            300L, new SubmitAttemptRequest(List.of(new SubmitAnswerItem(10L, 101L))), 5L
        );

        assertEquals(AttemptStatus.SUBMITTED, attempt.getStatus());
        assertEquals(new BigDecimal("100.00"), actual.percentage());
        assertEquals("A+", actual.grade());
    }
}
