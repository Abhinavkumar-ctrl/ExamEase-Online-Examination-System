package com.examease;

import com.examease.dto.AttemptDtos.AttemptViewResponse;
import com.examease.dto.AttemptDtos.FlagQuestionResponse;
import com.examease.dto.AttemptDtos.FlaggedQuestionsResponse;
import com.examease.dto.AttemptDtos.SubmitAnswerItem;
import com.examease.dto.AttemptDtos.SubmitAttemptRequest;
import com.examease.dto.QuestionDtos.StudentOptionDto;
import com.examease.dto.QuestionDtos.StudentQuestionDto;
import com.examease.dto.ResultDtos.ResultResponse;
import com.examease.entity.*;
import com.examease.exception.BadRequestException;
import com.examease.exception.DuplicateSubmissionException;
import com.examease.exception.ExamExpiredException;
import com.examease.exception.ForbiddenOperationException;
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

    @Test
    void startAttempt_withAccessCode_rejectsMissingOrWrongAndAllowsValid() {
        Exam exam = new Exam();
        exam.setId(2L);
        exam.setTitle("Protected Quiz");
        exam.setDurationMinutes(20);
        exam.setStartTime(LocalDateTime.now().minusMinutes(5));
        exam.setEndTime(LocalDateTime.now().plusHours(1));
        exam.setPublished(true);
        exam.setAccessCode("EXM-9999");

        User student = new User();
        student.setId(5L);
        Question q = new Question();
        q.setId(12L);

        when(examRepository.findById(2L)).thenReturn(Optional.of(exam));

        assertThrows(BadRequestException.class, () -> attemptService.startAttempt(2L, null, 5L));
        assertThrows(BadRequestException.class, () -> attemptService.startAttempt(2L, "   ", 5L));
        assertThrows(ForbiddenOperationException.class, () -> attemptService.startAttempt(2L, "WRONG", 5L));

        when(attemptRepository.findByStudentIdAndExamId(5L, 2L)).thenReturn(Optional.empty());
        when(questionRepository.findByExamIdOrderByDisplayOrderAscIdAsc(2L)).thenReturn(List.of(q));
        when(userRepository.findById(5L)).thenReturn(Optional.of(student));
        when(attemptRepository.save(any(ExamAttempt.class))).thenAnswer(inv -> {
            ExamAttempt a = inv.getArgument(0);
            a.setId(400L);
            return a;
        });
        when(questionService.toStudentDto(q)).thenReturn(
            new StudentQuestionDto(12L, "Q?", new BigDecimal("2.00"), 1, List.of(new StudentOptionDto(1L, "A")))
        );
        when(answerRepository.findByAttemptId(400L)).thenReturn(List.of());

        AttemptViewResponse ok = attemptService.startAttempt(2L, " EXM-9999 ", 5L);
        assertEquals(400L, ok.attemptId());
        assertTrue(ok.flaggedQuestionIds().isEmpty());
    }

    @Test
    void toggleQuestionFlag_preservesSelectedOptionAndTracksCount() {
        User student = new User();
        student.setId(5L);
        Exam exam = new Exam();
        exam.setId(1L);
        Question q = new Question();
        q.setId(10L);
        q.setExam(exam);

        Option selectedOpt = new Option();
        selectedOpt.setId(101L);

        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(300L);
        attempt.setStudent(student);
        attempt.setExam(exam);
        attempt.setDeadlineAt(LocalDateTime.now().plusMinutes(15));
        attempt.setStatus(AttemptStatus.IN_PROGRESS);

        StudentAnswer existingAnswer = new StudentAnswer();
        existingAnswer.setAttempt(attempt);
        existingAnswer.setQuestion(q);
        existingAnswer.setSelectedOption(selectedOpt);
        existingAnswer.setFlagged(false);

        when(attemptRepository.findById(300L)).thenReturn(Optional.of(attempt));
        when(questionRepository.findById(10L)).thenReturn(Optional.of(q));
        when(answerRepository.findByAttemptIdAndQuestionId(300L, 10L)).thenReturn(Optional.of(existingAnswer));
        when(answerRepository.save(any(StudentAnswer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(answerRepository.countByAttemptIdAndFlaggedTrue(300L)).thenReturn(1L, 0L);

        FlagQuestionResponse flaggedRes = attemptService.toggleQuestionFlag(300L, 10L, true, 5L);
        assertTrue(flaggedRes.flagged());
        assertEquals(1, flaggedRes.flaggedCount());
        assertSame(selectedOpt, existingAnswer.getSelectedOption());

        FlagQuestionResponse unflaggedRes = attemptService.toggleQuestionFlag(300L, 10L, false, 5L);
        assertFalse(unflaggedRes.flagged());
        assertEquals(0, unflaggedRes.flaggedCount());
        assertSame(selectedOpt, existingAnswer.getSelectedOption());
        verify(answerRepository, never()).findByAttemptId(300L);
    }

    @Test
    void toggleQuestionFlag_whenExpired_finalizesAttemptAndThrowsExamExpired() {
        User student = new User();
        student.setId(5L);
        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(300L);
        attempt.setStudent(student);
        attempt.setDeadlineAt(LocalDateTime.now().minusSeconds(45));
        attempt.setStatus(AttemptStatus.IN_PROGRESS);

        when(attemptRepository.findById(300L)).thenReturn(Optional.of(attempt));

        assertThrows(ExamExpiredException.class,
            () -> attemptService.toggleQuestionFlag(300L, 10L, true, 5L));
        assertEquals(AttemptStatus.EXPIRED, attempt.getStatus());
        verify(attemptRepository).save(attempt);
        verify(resultService).evaluateAttempt(attempt);
    }

    @Test
    void toggleQuestionFlag_afterSubmission_throwsDuplicateSubmission() {
        User student = new User();
        student.setId(5L);
        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(300L);
        attempt.setStudent(student);
        attempt.setStatus(AttemptStatus.SUBMITTED);

        when(attemptRepository.findById(300L)).thenReturn(Optional.of(attempt));

        assertThrows(DuplicateSubmissionException.class,
            () -> attemptService.toggleQuestionFlag(300L, 10L, true, 5L));
    }

    @Test
    void getFlaggedQuestions_returnsOnlyFlaggedIdsInAttemptOrder() {
        User student = new User();
        student.setId(5L);
        Exam exam = new Exam();
        exam.setId(1L);

        Question q1 = new Question();
        q1.setId(10L);
        q1.setExam(exam);
        Question q2 = new Question();
        q2.setId(20L);
        q2.setExam(exam);

        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(300L);
        attempt.setStudent(student);
        attempt.setExam(exam);

        StudentAnswer a1 = new StudentAnswer();
        a1.setQuestion(q1);
        a1.setFlagged(false);
        StudentAnswer a2 = new StudentAnswer();
        a2.setQuestion(q2);
        a2.setFlagged(true);

        when(attemptRepository.findById(300L)).thenReturn(Optional.of(attempt));
        when(questionRepository.findByExamIdOrderByDisplayOrderAscIdAsc(1L)).thenReturn(List.of(q1, q2));
        when(questionService.toStudentDto(q1)).thenReturn(new StudentQuestionDto(10L, "Q1", BigDecimal.ONE, 1, List.of()));
        when(questionService.toStudentDto(q2)).thenReturn(new StudentQuestionDto(20L, "Q2", BigDecimal.ONE, 2, List.of()));
        when(answerRepository.findByAttemptId(300L)).thenReturn(List.of(a1, a2));

        FlaggedQuestionsResponse res = attemptService.getFlaggedQuestions(300L, 5L);
        assertEquals(1, res.flaggedCount());
        assertEquals(List.of(20L), res.flaggedQuestionIds());
    }
}
