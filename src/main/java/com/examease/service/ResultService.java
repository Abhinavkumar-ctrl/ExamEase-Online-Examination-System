package com.examease.service;

import com.examease.dto.ResultDtos.LeaderboardEntryDto;
import com.examease.dto.ResultDtos.ResultResponse;
import com.examease.entity.*;
import com.examease.exception.ForbiddenOperationException;
import com.examease.exception.ResourceNotFoundException;
import com.examease.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ResultService {

    private final ResultRepository resultRepository;
    private final QuestionRepository questionRepository;
    private final StudentAnswerRepository answerRepository;
    private final ExamRepository examRepository;

    public ResultService(ResultRepository resultRepository,
                         QuestionRepository questionRepository,
                         StudentAnswerRepository answerRepository,
                         ExamRepository examRepository) {
        this.resultRepository = resultRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.examRepository = examRepository;
    }

    /**
     * Authoritative backend-only evaluation. Never trusts scores from the frontend.
     */
    @Transactional
    public Result evaluateAttempt(ExamAttempt attempt) {
        Optional<Result> existing = resultRepository.findByAttemptId(attempt.getId());
        if (existing.isPresent()) {
            return existing.get();
        }

        List<Question> questions = questionRepository.findByExamIdOrderByDisplayOrderAscIdAsc(attempt.getExam().getId());
        Map<Long, StudentAnswer> answerByQ = answerRepository.findByAttemptId(attempt.getId()).stream()
            .collect(Collectors.toMap(sa -> sa.getQuestion().getId(), Function.identity(), (a, b) -> b));

        BigDecimal scoreObtained = BigDecimal.ZERO;
        BigDecimal totalMarks = BigDecimal.ZERO;
        int correct = 0;
        int wrong = 0;
        int unanswered = 0;

        for (Question q : questions) {
            totalMarks = totalMarks.add(q.getMarks());
            StudentAnswer sa = answerByQ.get(q.getId());
            if (sa == null || sa.getSelectedOption() == null) {
                unanswered++;
                continue;
            }
            if (sa.getSelectedOption().isCorrect()) {
                scoreObtained = scoreObtained.add(q.getMarks());
                correct++;
            } else {
                wrong++;
            }
        }

        BigDecimal percentage = totalMarks.compareTo(BigDecimal.ZERO) > 0
            ? scoreObtained.multiply(BigDecimal.valueOf(100)).divide(totalMarks, 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        Result result = new Result();
        result.setAttempt(attempt);
        result.setScoreObtained(scoreObtained.setScale(2, RoundingMode.HALF_UP));
        result.setTotalMarks(totalMarks.setScale(2, RoundingMode.HALF_UP));
        result.setPercentage(percentage);
        result.setCorrectCount(correct);
        result.setWrongCount(wrong);
        result.setUnansweredCount(unanswered);
        result.setGrade(calculateGrade(percentage));
        result.setEvaluatedAt(LocalDateTime.now());

        return resultRepository.save(result);
    }

    @Transactional(readOnly = true)
    public Optional<Result> findByAttemptId(Long attemptId) {
        return resultRepository.findByAttemptId(attemptId);
    }

    @Transactional(readOnly = true)
    public ResultResponse getResultByAttempt(Long attemptId, Long currentUserId, boolean isAdmin, boolean isTeacher) {
        Result result = resultRepository.findByAttemptId(attemptId)
            .orElseThrow(() -> new ResourceNotFoundException("Result not found for this attempt."));
        ExamAttempt attempt = result.getAttempt();
        boolean isStudentOwner = attempt.getStudent().getId().equals(currentUserId);
        boolean isExamTeacher = isTeacher && attempt.getExam().getTeacher().getId().equals(currentUserId);

        if (!isAdmin && !isStudentOwner && !isExamTeacher) {
            throw new ForbiddenOperationException("You do not have permission to view this result.");
        }
        return toResultResponse(result);
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> getStudentHistory(Long studentId) {
        return resultRepository.findHistoryByStudentId(studentId).stream()
            .map(this::toResultResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ResultResponse> getResultsForExam(Long examId, Long currentUserId, boolean isAdmin) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException("Exam not found."));
        if (!isAdmin && !exam.getTeacher().getId().equals(currentUserId)) {
            throw new ForbiddenOperationException("You can only view results for your own exams.");
        }
        return resultRepository.findByExamId(examId).stream()
            .map(this::toResultResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDto> getLeaderboard(Long examId) {
        List<Result> source = (examId != null)
            ? resultRepository.findByExamId(examId)
            : resultRepository.findAllWithDetails();

        Map<Long, List<Result>> grouped = source.stream()
            .collect(Collectors.groupingBy(r -> r.getAttempt().getStudent().getId()));

        List<LeaderboardEntryDto> entries = new ArrayList<>();
        for (var entry : grouped.entrySet()) {
            List<Result> studentResults = entry.getValue();
            User student = studentResults.get(0).getAttempt().getStudent();
            BigDecimal totalScore = studentResults.stream()
                .map(Result::getScoreObtained)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalPossible = studentResults.stream()
                .map(Result::getTotalMarks)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avgPct = studentResults.stream()
                .map(Result::getPercentage)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(studentResults.size()), 2, RoundingMode.HALF_UP);

            entries.add(new LeaderboardEntryDto(
                0,
                student.getId(),
                student.getFullName(),
                studentResults.size(),
                totalScore.setScale(2, RoundingMode.HALF_UP),
                totalPossible.setScale(2, RoundingMode.HALF_UP),
                avgPct,
                calculateGrade(avgPct)
            ));
        }

        entries.sort(Comparator.comparing(LeaderboardEntryDto::averagePercentage).reversed()
            .thenComparing(LeaderboardEntryDto::totalScore, Comparator.reverseOrder())
            .thenComparing(LeaderboardEntryDto::studentName));

        List<LeaderboardEntryDto> ranked = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardEntryDto e = entries.get(i);
            ranked.add(new LeaderboardEntryDto(
                i + 1, e.studentId(), e.studentName(), e.examsTaken(),
                e.totalScore(), e.totalPossible(), e.averagePercentage(), e.topGrade()
            ));
        }
        return ranked;
    }

    public String calculateGrade(BigDecimal percentage) {
        double p = percentage.doubleValue();
        if (p >= 90.0) return "A+";
        if (p >= 80.0) return "A";
        if (p >= 70.0) return "B+";
        if (p >= 60.0) return "B";
        if (p >= 50.0) return "C";
        if (p >= 40.0) return "D";
        return "F";
    }

    public ResultResponse toResultResponse(Result r) {
        ExamAttempt a = r.getAttempt();
        return new ResultResponse(
            r.getId(),
            a.getId(),
            a.getExam().getId(),
            a.getExam().getTitle(),
            a.getStudent().getId(),
            a.getStudent().getFullName(),
            a.getStudent().getEmail(),
            r.getScoreObtained(),
            r.getTotalMarks(),
            r.getPercentage(),
            r.getCorrectCount(),
            r.getWrongCount(),
            r.getUnansweredCount(),
            r.getGrade(),
            a.getStatus().name(),
            r.getEvaluatedAt()
        );
    }
}
