package com.examease.service;

import com.examease.dto.AttemptDtos.*;
import com.examease.dto.QuestionDtos.StudentOptionDto;
import com.examease.dto.QuestionDtos.StudentQuestionDto;
import com.examease.dto.ResultDtos.ResultResponse;
import com.examease.entity.*;
import com.examease.exception.*;
import com.examease.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ExamAttemptService {

    private static final long GRACE_SECONDS = 30; // small network latency grace window for auto-submit

    private final ExamRepository examRepository;
    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final OptionRepository optionRepository;
    private final ExamAttemptRepository attemptRepository;
    private final StudentAnswerRepository answerRepository;
    private final QuestionService questionService;
    private final ResultService resultService;

    public ExamAttemptService(ExamRepository examRepository,
                              UserRepository userRepository,
                              QuestionRepository questionRepository,
                              OptionRepository optionRepository,
                              ExamAttemptRepository attemptRepository,
                              StudentAnswerRepository answerRepository,
                              QuestionService questionService,
                              ResultService resultService) {
        this.examRepository = examRepository;
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.questionService = questionService;
        this.resultService = resultService;
    }

    @Transactional
    public AttemptViewResponse startAttempt(Long examId, Long studentId) {
        return startAttempt(examId, null, studentId);
    }

    @Transactional
    public AttemptViewResponse startAttempt(Long examId, String accessCode, Long studentId) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException("Exam not found."));

        if (!exam.isPublished()) {
            throw new ForbiddenOperationException("This examination is not published.");
        }

        validateAccessCodeIfRequired(exam, accessCode);

        // Resume if an active attempt already exists; block if already submitted/expired
        var existingOpt = attemptRepository.findByStudentIdAndExamId(studentId, examId);
        if (existingOpt.isPresent()) {
            ExamAttempt existing = existingOpt.get();
            if (existing.getStatus() == AttemptStatus.IN_PROGRESS) {
                if (LocalDateTime.now().isAfter(existing.getDeadlineAt())) {
                    finalizeExpiredAttempt(existing);
                    throw new ExamExpiredException("Your examination timer has expired. Answers saved so far have been evaluated.");
                }
                return buildAttemptView(existing);
            }
            throw new DuplicateSubmissionException("You have already attempted this examination.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(exam.getStartTime())) {
            throw new BadRequestException("This examination has not started yet.");
        }
        if (now.isAfter(exam.getEndTime())) {
            throw new ExamExpiredException("This examination window has already ended.");
        }

        List<Question> questions = questionRepository.findByExamIdOrderByDisplayOrderAscIdAsc(examId);
        if (questions.isEmpty()) {
            throw new BadRequestException("This examination has no questions configured yet.");
        }

        User student = userRepository.findById(studentId)
            .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));

        LocalDateTime computedDeadline = now.plusMinutes(exam.getDurationMinutes());
        if (computedDeadline.isAfter(exam.getEndTime())) {
            computedDeadline = exam.getEndTime();
        }

        ExamAttempt attempt = new ExamAttempt();
        attempt.setStudent(student);
        attempt.setExam(exam);
        attempt.setStartedAt(now);
        attempt.setDeadlineAt(computedDeadline);
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        ExamAttempt saved = attemptRepository.save(attempt);

        return buildAttemptView(saved);
    }

    @Transactional(readOnly = true)
    public AttemptViewResponse getAttemptView(Long attemptId, Long studentId) {
        ExamAttempt attempt = getOwnedAttempt(attemptId, studentId);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new DuplicateSubmissionException("This attempt has already been submitted.");
        }
        return buildAttemptView(attempt);
    }

    @Transactional
    public SavedAnswerDto saveSingleAnswer(Long attemptId, SubmitAnswerItem item, Long studentId) {
        ExamAttempt attempt = getOwnedAttempt(attemptId, studentId);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new DuplicateSubmissionException("Cannot modify answers after submission.");
        }
        if (LocalDateTime.now().isAfter(attempt.getDeadlineAt().plusSeconds(GRACE_SECONDS))) {
            finalizeExpiredAttempt(attempt);
            throw new ExamExpiredException("Examination time has expired.");
        }
        upsertAnswer(attempt, item);
        return new SavedAnswerDto(item.questionId(), item.selectedOptionId());
    }

    @Transactional
    public FlagQuestionResponse toggleQuestionFlag(Long attemptId, Long questionId, boolean flagged, Long studentId) {
        ExamAttempt attempt = getOwnedAttempt(attemptId, studentId);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new DuplicateSubmissionException("Cannot modify question flags after submission.");
        }
        if (LocalDateTime.now().isAfter(attempt.getDeadlineAt().plusSeconds(GRACE_SECONDS))) {
            finalizeExpiredAttempt(attempt);
            throw new ExamExpiredException("Examination time has expired.");
        }
        Question question = questionRepository.findById(questionId)
            .filter(q -> q.getExam().getId().equals(attempt.getExam().getId()))
            .orElseThrow(() -> new BadRequestException("Question does not belong to this examination."));

        StudentAnswer answer = answerRepository.findByAttemptIdAndQuestionId(attempt.getId(), question.getId())
            .orElseGet(() -> {
                StudentAnswer sa = new StudentAnswer();
                sa.setAttempt(attempt);
                sa.setQuestion(question);
                return sa;
            });
        answer.setFlagged(flagged);
        answerRepository.save(answer);

        int flaggedCount = (int) answerRepository.findByAttemptId(attempt.getId()).stream()
            .filter(StudentAnswer::isFlagged)
            .count();
        return new FlagQuestionResponse(attempt.getId(), question.getId(), answer.isFlagged(), flaggedCount);
    }

    @Transactional(readOnly = true)
    public FlaggedQuestionsResponse getFlaggedQuestions(Long attemptId, Long studentId) {
        ExamAttempt attempt = getOwnedAttempt(attemptId, studentId);
        List<StudentQuestionDto> orderedQuestions = buildShuffledQuestions(attempt);
        Set<Long> flaggedSet = answerRepository.findByAttemptId(attempt.getId()).stream()
            .filter(StudentAnswer::isFlagged)
            .map(sa -> sa.getQuestion().getId())
            .collect(Collectors.toSet());
        List<Long> orderedFlaggedIds = orderedQuestions.stream()
            .map(StudentQuestionDto::id)
            .filter(flaggedSet::contains)
            .toList();
        return new FlaggedQuestionsResponse(attempt.getId(), orderedFlaggedIds, orderedFlaggedIds.size());
    }

    @Transactional
    public ResultResponse submitAttempt(Long attemptId, SubmitAttemptRequest req, Long studentId) {
        ExamAttempt attempt = getOwnedAttempt(attemptId, studentId);

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new DuplicateSubmissionException("Duplicate submission rejected: this exam attempt was already finalized.");
        }

        LocalDateTime now = LocalDateTime.now();
        boolean expired = now.isAfter(attempt.getDeadlineAt().plusSeconds(GRACE_SECONDS));

        // Only persist submitted payload if within server deadline + brief network grace window
        if (!expired && req != null && req.answers() != null) {
            for (SubmitAnswerItem item : req.answers()) {
                upsertAnswer(attempt, item);
            }
        }

        attempt.setSubmittedAt(now);
        attempt.setStatus(expired ? AttemptStatus.EXPIRED : AttemptStatus.SUBMITTED);
        attemptRepository.save(attempt);

        // Backend-only authoritative evaluation
        Result result = resultService.evaluateAttempt(attempt);
        return resultService.toResultResponse(result);
    }

    @Transactional(readOnly = true)
    public List<AttemptSummaryDto> getAttemptsForExam(Long examId, Long currentUserId, boolean isAdmin) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException("Exam not found."));
        if (!isAdmin && !exam.getTeacher().getId().equals(currentUserId)) {
            throw new ForbiddenOperationException("You can only view attempts for your own exams.");
        }
        return attemptRepository.findByExamIdOrderByStartedAtDesc(examId).stream()
            .map(a -> {
                var rOpt = resultService.findByAttemptId(a.getId());
                return new AttemptSummaryDto(
                    a.getId(),
                    exam.getId(),
                    exam.getTitle(),
                    a.getStudent().getId(),
                    a.getStudent().getFullName(),
                    a.getStudent().getEmail(),
                    a.getStartedAt(),
                    a.getSubmittedAt(),
                    a.getStatus().name(),
                    rOpt.map(Result::getScoreObtained).orElse(null),
                    rOpt.map(Result::getTotalMarks).orElse(exam.getTotalMarks()),
                    rOpt.map(Result::getPercentage).orElse(null),
                    rOpt.map(Result::getGrade).orElse(null)
                );
            })
            .toList();
    }

    private void finalizeExpiredAttempt(ExamAttempt attempt) {
        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {
            attempt.setStatus(AttemptStatus.EXPIRED);
            attempt.setSubmittedAt(LocalDateTime.now());
            attemptRepository.save(attempt);
            resultService.evaluateAttempt(attempt);
        }
    }

    private void upsertAnswer(ExamAttempt attempt, SubmitAnswerItem item) {
        Question question = questionRepository.findById(item.questionId())
            .filter(q -> q.getExam().getId().equals(attempt.getExam().getId()))
            .orElseThrow(() -> new BadRequestException("Question does not belong to this examination."));

        Option selectedOption = null;
        if (item.selectedOptionId() != null) {
            selectedOption = optionRepository.findById(item.selectedOptionId())
                .filter(o -> o.getQuestion().getId().equals(question.getId()))
                .orElseThrow(() -> new BadRequestException("Selected option does not belong to the specified question."));
        }

        StudentAnswer answer = answerRepository.findByAttemptIdAndQuestionId(attempt.getId(), question.getId())
            .orElseGet(() -> {
                StudentAnswer sa = new StudentAnswer();
                sa.setAttempt(attempt);
                sa.setQuestion(question);
                return sa;
            });
        answer.setSelectedOption(selectedOption);
        answerRepository.save(answer);
    }

    private AttemptViewResponse buildAttemptView(ExamAttempt attempt) {
        Exam exam = attempt.getExam();
        List<StudentQuestionDto> sanitizedQuestions = buildShuffledQuestions(attempt);

        List<StudentAnswer> allAnswers = answerRepository.findByAttemptId(attempt.getId());
        List<SavedAnswerDto> saved = allAnswers.stream()
            .filter(sa -> sa.getSelectedOption() != null)
            .map(sa -> new SavedAnswerDto(sa.getQuestion().getId(), sa.getSelectedOption().getId()))
            .toList();

        Set<Long> flaggedSet = allAnswers.stream()
            .filter(StudentAnswer::isFlagged)
            .map(sa -> sa.getQuestion().getId())
            .collect(Collectors.toSet());
        List<Long> flaggedQuestionIds = sanitizedQuestions.stream()
            .map(StudentQuestionDto::id)
            .filter(flaggedSet::contains)
            .toList();

        long remaining = Math.max(0, Duration.between(LocalDateTime.now(), attempt.getDeadlineAt()).getSeconds());

        return new AttemptViewResponse(
            attempt.getId(),
            exam.getId(),
            exam.getTitle(),
            exam.getInstructions(),
            exam.getDurationMinutes(),
            exam.getTotalMarks(),
            attempt.getStartedAt(),
            attempt.getDeadlineAt(),
            remaining,
            attempt.getStatus().name(),
            sanitizedQuestions,
            saved,
            flaggedQuestionIds
        );
    }

    private List<StudentQuestionDto> buildShuffledQuestions(ExamAttempt attempt) {
        long seed = attempt.getId() != null ? attempt.getId() : System.nanoTime();
        Random random = new Random(seed);

        List<StudentQuestionDto> sanitizedQuestions = new ArrayList<>(
            questionRepository.findByExamIdOrderByDisplayOrderAscIdAsc(attempt.getExam().getId()).stream()
                .map(questionService::toStudentDto)
                .map(q -> {
                    List<StudentOptionDto> shuffledOptions = new ArrayList<>(q.options());
                    Collections.shuffle(shuffledOptions, random);
                    return new StudentQuestionDto(
                        q.id(),
                        q.questionText(),
                        q.marks(),
                        q.displayOrder(),
                        shuffledOptions
                    );
                })
                .toList()
        );
        Collections.shuffle(sanitizedQuestions, random);
        return sanitizedQuestions;
    }

    private void validateAccessCodeIfRequired(Exam exam, String providedCode) {
        String expected = exam.getAccessCode();
        if (expected == null || expected.isBlank()) {
            return;
        }
        if (providedCode == null || providedCode.isBlank()) {
            throw new BadRequestException("Access code is required to start this examination.");
        }
        byte[] expectedBytes = expected.trim().getBytes(StandardCharsets.UTF_8);
        byte[] actualBytes = providedCode.trim().getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedBytes, actualBytes)) {
            throw new ForbiddenOperationException("Invalid exam access code. Please verify the code with your teacher.");
        }
    }

    private ExamAttempt getOwnedAttempt(Long attemptId, Long studentId) {
        ExamAttempt attempt = attemptRepository.findById(attemptId)
            .orElseThrow(() -> new ResourceNotFoundException("Examination attempt not found."));
        if (!attempt.getStudent().getId().equals(studentId)) {
            throw new ForbiddenOperationException("You can only access your own examination attempts.");
        }
        return attempt;
    }
}
