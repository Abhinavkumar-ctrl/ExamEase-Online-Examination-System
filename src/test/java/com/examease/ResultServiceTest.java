package com.examease;

import com.examease.dto.ResultDtos.LeaderboardEntryDto;
import com.examease.entity.*;
import com.examease.repository.ExamRepository;
import com.examease.repository.QuestionRepository;
import com.examease.repository.ResultRepository;
import com.examease.repository.StudentAnswerRepository;
import com.examease.service.ResultService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResultServiceTest {

    @Mock private ResultRepository resultRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private StudentAnswerRepository answerRepository;
    @Mock private ExamRepository examRepository;

    @InjectMocks private ResultService resultService;

    @Test
    void evaluateAttempt_calculatesExactScorePercentageAndCounts() {
        Exam exam = new Exam();
        exam.setId(1L);

        ExamAttempt attempt = new ExamAttempt();
        attempt.setId(10L);
        attempt.setExam(exam);

        Question q1 = makeQuestion(1L, exam, "2.00");
        Question q2 = makeQuestion(2L, exam, "3.00");
        Question q3 = makeQuestion(3L, exam, "5.00");

        Option correctOpt = new Option();
        correctOpt.setCorrect(true);
        Option wrongOpt = new Option();
        wrongOpt.setCorrect(false);

        StudentAnswer a1 = makeAnswer(attempt, q1, correctOpt);
        StudentAnswer a2 = makeAnswer(attempt, q2, wrongOpt);
        // q3 unanswered

        when(resultRepository.findByAttemptId(10L)).thenReturn(Optional.empty());
        when(questionRepository.findByExamIdOrderByDisplayOrderAscIdAsc(1L)).thenReturn(List.of(q1, q2, q3));
        when(answerRepository.findByAttemptId(10L)).thenReturn(List.of(a1, a2));
        when(resultRepository.save(any(Result.class))).thenAnswer(inv -> inv.getArgument(0));

        Result res = resultService.evaluateAttempt(attempt);

        assertEquals(new BigDecimal("2.00"), res.getScoreObtained());
        assertEquals(new BigDecimal("10.00"), res.getTotalMarks());
        assertEquals(new BigDecimal("20.00"), res.getPercentage());
        assertEquals(1, res.getCorrectCount());
        assertEquals(1, res.getWrongCount());
        assertEquals(1, res.getUnansweredCount());
        assertEquals("F", res.getGrade());
    }

    @Test
    void getLeaderboard_ranksStudentsByAveragePercentageDescending() {
        Result r1 = makeResult(1L, "Alice", "90.00", "9.00", "10.00");
        Result r2 = makeResult(2L, "Bob", "60.00", "6.00", "10.00");
        Result r3 = makeResult(3L, "Charlie", "95.00", "9.50", "10.00");

        when(resultRepository.findAllWithDetails()).thenReturn(List.of(r1, r2, r3));

        List<LeaderboardEntryDto> board = resultService.getLeaderboard(null);

        assertEquals(3, board.size());
        assertEquals("Charlie", board.get(0).studentName());
        assertEquals(1, board.get(0).rank());
        assertEquals("Alice", board.get(1).studentName());
        assertEquals("Bob", board.get(2).studentName());
    }

    private Question makeQuestion(Long id, Exam exam, String marks) {
        Question q = new Question();
        q.setId(id);
        q.setExam(exam);
        q.setMarks(new BigDecimal(marks));
        return q;
    }

    private StudentAnswer makeAnswer(ExamAttempt a, Question q, Option o) {
        StudentAnswer sa = new StudentAnswer();
        sa.setAttempt(a);
        sa.setQuestion(q);
        sa.setSelectedOption(o);
        return sa;
    }

    private Result makeResult(Long studentId, String name, String pct, String score, String total) {
        User u = new User();
        u.setId(studentId);
        u.setFullName(name);
        ExamAttempt a = new ExamAttempt();
        a.setStudent(u);
        Result r = new Result();
        r.setAttempt(a);
        r.setPercentage(new BigDecimal(pct));
        r.setScoreObtained(new BigDecimal(score));
        r.setTotalMarks(new BigDecimal(total));
        return r;
    }
}
