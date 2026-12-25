package com.examease.service;

import com.examease.dto.ExamDtos.ExamRequest;
import com.examease.dto.ExamDtos.ExamResponse;
import com.examease.dto.PageResponse;
import com.examease.entity.Exam;
import com.examease.entity.ExamAttempt;
import com.examease.entity.Question;
import com.examease.entity.User;
import com.examease.exception.BadRequestException;
import com.examease.exception.ConflictException;
import com.examease.exception.ForbiddenOperationException;
import com.examease.exception.ResourceNotFoundException;
import com.examease.repository.ExamAttemptRepository;
import com.examease.repository.ExamRepository;
import com.examease.repository.QuestionRepository;
import com.examease.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class ExamService {

    private static final String ACCESS_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Pattern ACCESS_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{4,32}$");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ExamRepository examRepository;
    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final ExamAttemptRepository attemptRepository;

    public ExamService(ExamRepository examRepository,
                       UserRepository userRepository,
                       QuestionRepository questionRepository,
                       ExamAttemptRepository attemptRepository) {
        this.examRepository = examRepository;
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
    }

    @Transactional
    public ExamResponse createExam(ExamRequest req, Long teacherId) {
        validateSchedule(req.startTime(), req.endTime(), req.durationMinutes());
        String normalizedCode = normalizeAndValidateAccessCode(req.accessCode(), null);
        User teacher = userRepository.findById(teacherId)
            .orElseThrow(() -> new ResourceNotFoundException("Teacher account not found."));

        Exam exam = new Exam();
        exam.setTitle(req.title().trim());
        exam.setDescription(trimOrNull(req.description()));
        exam.setInstructions(trimOrNull(req.instructions()));
        exam.setDurationMinutes(req.durationMinutes());
        exam.setStartTime(req.startTime());
        exam.setEndTime(req.endTime());
        exam.setPublished(Boolean.TRUE.equals(req.published()));
        exam.setAccessCode(normalizedCode);
        exam.setTotalMarks(BigDecimal.ZERO);
        exam.setTeacher(teacher);

        return toResponse(examRepository.save(exam), null, true);
    }

    @Transactional
    public ExamResponse updateExam(Long examId, ExamRequest req, Long teacherId) {
        validateSchedule(req.startTime(), req.endTime(), req.durationMinutes());
        Exam exam = getOwnedExam(examId, teacherId);

        exam.setTitle(req.title().trim());
        exam.setDescription(trimOrNull(req.description()));
        exam.setInstructions(trimOrNull(req.instructions()));
        exam.setDurationMinutes(req.durationMinutes());
        exam.setStartTime(req.startTime());
        exam.setEndTime(req.endTime());
        if (req.accessCode() != null) {
            exam.setAccessCode(normalizeAndValidateAccessCode(req.accessCode(), examId));
        }
        if (req.published() != null) {
            if (req.published() && questionRepository.countByExamId(examId) == 0) {
                throw new BadRequestException("Cannot publish an exam with zero questions. Add questions first.");
            }
            exam.setPublished(req.published());
        }
        return toResponse(examRepository.save(exam), null, true);
    }

    @Transactional
    public ExamResponse updateAvailability(Long examId, boolean published, Long teacherId) {
        Exam exam = getOwnedExam(examId, teacherId);
        if (published && questionRepository.countByExamId(examId) == 0) {
            throw new BadRequestException("Add at least one MCQ question before publishing this exam.");
        }
        exam.setPublished(published);
        return toResponse(examRepository.save(exam), null, true);
    }

    @Transactional(readOnly = true)
    public String generateUniqueAccessCode() {
        for (int attempt = 0; attempt < 25; attempt++) {
            StringBuilder sb = new StringBuilder("EXM-");
            for (int i = 0; i < 6; i++) {
                sb.append(ACCESS_CODE_CHARS.charAt(SECURE_RANDOM.nextInt(ACCESS_CODE_CHARS.length())));
            }
            String candidate = sb.toString();
            if (!examRepository.existsByAccessCodeIgnoreCase(candidate)) {
                return candidate;
            }
        }
        throw new ConflictException("Unable to generate a unique access code. Please try again.");
    }

    @Transactional
    public ExamResponse generateAndAssignAccessCode(Long examId, Long teacherId) {
        Exam exam = getOwnedExam(examId, teacherId);
        exam.setAccessCode(generateUniqueAccessCode());
        return toResponse(examRepository.save(exam), null, true);
    }

    @Transactional
    public ExamResponse updateAccessCode(Long examId, String rawAccessCode, Long teacherId) {
        Exam exam = getOwnedExam(examId, teacherId);
        exam.setAccessCode(normalizeAndValidateAccessCode(rawAccessCode, examId));
        return toResponse(examRepository.save(exam), null, true);
    }

    @Transactional
    public void deleteExam(Long examId, Long teacherId) {
        Exam exam = getOwnedExam(examId, teacherId);
        examRepository.delete(exam);
    }

    @Transactional(readOnly = true)
    public PageResponse<ExamResponse> getTeacherExams(Long teacherId, String search, Boolean published, int page, int size) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<Exam> paged = examRepository.searchTeacherExams(
            teacherId, cleanSearch, published, PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)), Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        List<ExamResponse> items = paged.getContent().stream().map(e -> toResponse(e, null, true)).toList();
        return new PageResponse<>(items, paged.getNumber(), paged.getSize(), paged.getTotalElements(), paged.getTotalPages());
    }

    @Transactional(readOnly = true)
    public PageResponse<ExamResponse> getAvailableExamsForStudent(Long studentId, String search, int page, int size) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<Exam> paged = examRepository.searchPublishedExams(
            cleanSearch, PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)), Sort.by(Sort.Direction.ASC, "endTime"))
        );
        List<ExamResponse> items = paged.getContent().stream().map(e -> toResponse(e, studentId, false)).toList();
        return new PageResponse<>(items, paged.getNumber(), paged.getSize(), paged.getTotalElements(), paged.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ExamResponse getExamDetails(Long examId, Long currentUserId, boolean isAdmin, boolean isTeacher) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException("Exam not found with ID: " + examId));
        if (!isAdmin) {
            if (isTeacher && !exam.getTeacher().getId().equals(currentUserId)) {
                throw new ForbiddenOperationException("You can only view your own exams.");
            }
            if (!isTeacher && !exam.isPublished()) {
                throw new ForbiddenOperationException("This examination is not currently published.");
            }
        }
        boolean includeAccessCode = isAdmin || isTeacher;
        return toResponse(exam, (!isAdmin && !isTeacher) ? currentUserId : null, includeAccessCode);
    }

    @Transactional
    public void recalculateTotalMarks(Exam exam) {
        List<Question> questions = questionRepository.findByExamIdOrderByDisplayOrderAscIdAsc(exam.getId());
        BigDecimal total = questions.stream()
            .map(Question::getMarks)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        exam.setTotalMarks(total);
        examRepository.save(exam);
    }

    @Transactional
    public boolean updateResultsVisibility(Long examId, boolean resultsVisible, Long teacherId) {
        Exam exam = getOwnedExam(examId, teacherId);
        exam.setResultsVisible(resultsVisible);
        examRepository.save(exam);
        return exam.isResultsVisible();
    }

    @Transactional(readOnly = true)
    public boolean isResultsVisible(Long examId) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException("Exam not found with ID: " + examId));
        return exam.isResultsVisible();
    }

    public Exam getOwnedExam(Long examId, Long teacherId) {
        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResourceNotFoundException("Exam not found with ID: " + examId));
        if (!exam.getTeacher().getId().equals(teacherId)) {
            throw new ForbiddenOperationException("You do not have permission to modify another teacher's exam.");
        }
        return exam;
    }

    private void validateSchedule(LocalDateTime startTime, LocalDateTime endTime, Integer durationMinutes) {
        if (startTime == null || endTime == null) {
            throw new BadRequestException("Start time and end time are required.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new BadRequestException("Exam end time must be after the start time.");
        }
        if (durationMinutes == null || durationMinutes < 1) {
            throw new BadRequestException("Exam duration must be at least 1 minute.");
        }
    }

    private String normalizeAndValidateAccessCode(String raw, Long excludeExamId) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String code = raw.trim();
        if (!ACCESS_CODE_PATTERN.matcher(code).matches()) {
            throw new BadRequestException("Access code must be 4–32 characters using letters, numbers, hyphens, or underscores.");
        }
        boolean exists = (excludeExamId == null)
            ? examRepository.existsByAccessCodeIgnoreCase(code)
            : examRepository.existsByAccessCodeIgnoreCaseAndIdNot(code, excludeExamId);
        if (exists) {
            throw new ConflictException("This access code is already assigned to another examination. Please choose or generate a unique code.");
        }
        return code;
    }

    public ExamResponse toResponse(Exam exam, Long studentId) {
        return toResponse(exam, studentId, studentId == null);
    }

    public ExamResponse toResponse(Exam exam, Long studentId, boolean includeAccessCode) {
        LocalDateTime now = LocalDateTime.now();
        String windowStatus;
        if (now.isBefore(exam.getStartTime())) {
            windowStatus = "UPCOMING";
        } else if (now.isAfter(exam.getEndTime())) {
            windowStatus = "ENDED";
        } else {
            windowStatus = "LIVE";
        }

        String studentStatus = null;
        Long studentAttemptId = null;
        if (studentId != null) {
            Optional<ExamAttempt> opt = attemptRepository.findByStudentIdAndExamId(studentId, exam.getId());
            if (opt.isPresent()) {
                studentStatus = opt.get().getStatus().name();
                studentAttemptId = opt.get().getId();
            }
        }

        int qCount = (int) questionRepository.countByExamId(exam.getId());
        long aCount = attemptRepository.countByExamId(exam.getId());
        boolean requiresAccessCode = exam.getAccessCode() != null && !exam.getAccessCode().isBlank();
        String visibleCode = includeAccessCode ? exam.getAccessCode() : null;

        return new ExamResponse(
            exam.getId(),
            exam.getTitle(),
            exam.getDescription(),
            exam.getInstructions(),
            exam.getDurationMinutes(),
            exam.getStartTime(),
            exam.getEndTime(),
            exam.getTotalMarks(),
            exam.isPublished(),
            requiresAccessCode,
            visibleCode,
            qCount,
            aCount,
            exam.getTeacher().getId(),
            exam.getTeacher().getFullName(),
            windowStatus,
            studentStatus,
            studentAttemptId,
            exam.getCreatedAt()
        );
    }

    private String trimOrNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
