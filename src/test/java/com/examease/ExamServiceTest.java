package com.examease;

import com.examease.dto.ExamDtos.ExamRequest;
import com.examease.dto.ExamDtos.ExamResponse;
import com.examease.entity.Exam;
import com.examease.entity.User;
import com.examease.exception.BadRequestException;
import com.examease.exception.ConflictException;
import com.examease.exception.ForbiddenOperationException;
import com.examease.repository.ExamAttemptRepository;
import com.examease.repository.ExamRepository;
import com.examease.repository.QuestionRepository;
import com.examease.repository.UserRepository;
import com.examease.service.ExamService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamServiceTest {

    @Mock private ExamRepository examRepository;
    @Mock private UserRepository userRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private ExamAttemptRepository attemptRepository;

    @InjectMocks private ExamService examService;

    @Test
    void createExam_validScheduleSavesDraft() {
        User teacher = new User();
        teacher.setId(7L);
        teacher.setFullName("Prof. Sharma");

        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusDays(2);
        ExamRequest req = new ExamRequest("DevOps Quiz", "Covers Docker", "No cheating", 30, start, end, false);

        when(userRepository.findById(7L)).thenReturn(Optional.of(teacher));
        when(examRepository.save(any(Exam.class))).thenAnswer(inv -> {
            Exam e = inv.getArgument(0);
            e.setId(100L);
            return e;
        });
        when(questionRepository.countByExamId(100L)).thenReturn(0L);
        when(attemptRepository.countByExamId(100L)).thenReturn(0L);

        ExamResponse res = examService.createExam(req, 7L);

        assertEquals(100L, res.id());
        assertEquals("DevOps Quiz", res.title());
        assertFalse(res.published());
        assertEquals("UPCOMING", res.windowStatus());
    }

    @Test
    void createExam_endTimeBeforeStartTime_throwsBadRequest() {
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        LocalDateTime end = start.minusHours(3);
        ExamRequest req = new ExamRequest("Invalid Exam", "desc", "inst", 30, start, end, false);

        assertThrows(BadRequestException.class, () -> examService.createExam(req, 7L));
    }

    @Test
    void deleteExam_byNonOwnerTeacher_throwsForbidden() {
        User owner = new User();
        owner.setId(7L);
        Exam exam = new Exam();
        exam.setId(50L);
        exam.setTeacher(owner);

        when(examRepository.findById(50L)).thenReturn(Optional.of(exam));

        assertThrows(ForbiddenOperationException.class, () -> examService.deleteExam(50L, 99L));
    }

    @Test
    void publishExam_withZeroQuestions_throwsBadRequest() {
        User owner = new User();
        owner.setId(7L);
        Exam exam = new Exam();
        exam.setId(50L);
        exam.setTeacher(owner);

        when(examRepository.findById(50L)).thenReturn(Optional.of(exam));
        when(questionRepository.countByExamId(50L)).thenReturn(0L);

        assertThrows(BadRequestException.class, () -> examService.updateAvailability(50L, true, 7L));
    }

    @Test
    void createExam_withValidAccessCode_savesCodeAndExposesForTeacher() {
        User teacher = new User();
        teacher.setId(7L);
        teacher.setFullName("Prof. Sharma");

        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusDays(1);
        ExamRequest req = new ExamRequest("Secure Quiz", "desc", "inst", 30, start, end, false, "  SEC-2026  ");

        when(examRepository.existsByAccessCodeIgnoreCase("SEC-2026")).thenReturn(false);
        when(userRepository.findById(7L)).thenReturn(Optional.of(teacher));
        when(examRepository.save(any(Exam.class))).thenAnswer(inv -> {
            Exam e = inv.getArgument(0);
            e.setId(101L);
            return e;
        });
        when(questionRepository.countByExamId(101L)).thenReturn(0L);
        when(attemptRepository.countByExamId(101L)).thenReturn(0L);

        ExamResponse res = examService.createExam(req, 7L);

        assertTrue(res.requiresAccessCode());
        assertEquals("SEC-2026", res.accessCode());
    }

    @Test
    void createExam_withDuplicateAccessCode_throwsConflict() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusDays(1);
        ExamRequest req = new ExamRequest("Quiz 2", "desc", "inst", 30, start, end, false, "DUP-CODE");

        when(examRepository.existsByAccessCodeIgnoreCase("DUP-CODE")).thenReturn(true);

        assertThrows(ConflictException.class, () -> examService.createExam(req, 7L));
    }

    @Test
    void createExam_withTooShortAccessCode_throwsBadRequest() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusDays(1);
        ExamRequest req = new ExamRequest("Quiz 3", "desc", "inst", 30, start, end, false, "AB");

        assertThrows(BadRequestException.class, () -> examService.createExam(req, 7L));
    }

    @Test
    void generateAndAssignAccessCode_savesUniqueCodeForOwner() {
        User owner = new User();
        owner.setId(7L);
        owner.setFullName("Prof. Sharma");

        Exam exam = new Exam();
        exam.setId(55L);
        exam.setTitle("Cloud Exam");
        exam.setDurationMinutes(30);
        exam.setStartTime(LocalDateTime.now().minusMinutes(5));
        exam.setEndTime(LocalDateTime.now().plusHours(2));
        exam.setTeacher(owner);

        when(examRepository.findById(55L)).thenReturn(Optional.of(exam));
        when(examRepository.existsByAccessCodeIgnoreCase(any())).thenReturn(false);
        when(examRepository.save(any(Exam.class))).thenAnswer(inv -> inv.getArgument(0));
        when(questionRepository.countByExamId(55L)).thenReturn(2L);
        when(attemptRepository.countByExamId(55L)).thenReturn(0L);

        ExamResponse res = examService.generateAndAssignAccessCode(55L, 7L);

        assertTrue(res.requiresAccessCode());
        assertNotNull(res.accessCode());
        assertTrue(res.accessCode().startsWith("EXM-"));
        assertEquals(10, res.accessCode().length());
    }

    @Test
    void updateAccessCode_blankClearsCodeAndStudentViewNeverLeaksCode() {
        User owner = new User();
        owner.setId(7L);
        owner.setFullName("Prof. Sharma");

        Exam exam = new Exam();
        exam.setId(56L);
        exam.setTitle("Protected Exam");
        exam.setDurationMinutes(20);
        exam.setStartTime(LocalDateTime.now().minusMinutes(5));
        exam.setEndTime(LocalDateTime.now().plusHours(1));
        exam.setPublished(true);
        exam.setAccessCode("SECRET-99");
        exam.setTeacher(owner);

        when(questionRepository.countByExamId(56L)).thenReturn(1L);
        when(attemptRepository.countByExamId(56L)).thenReturn(0L);
        when(attemptRepository.findByStudentIdAndExamId(22L, 56L)).thenReturn(Optional.empty());

        ExamResponse studentView = examService.toResponse(exam, 22L, false);
        assertTrue(studentView.requiresAccessCode());
        assertNull(studentView.accessCode());

        when(examRepository.findById(56L)).thenReturn(Optional.of(exam));
        when(examRepository.save(any(Exam.class))).thenAnswer(inv -> inv.getArgument(0));

        ExamResponse cleared = examService.updateAccessCode(56L, "   ", 7L);
        assertFalse(cleared.requiresAccessCode());
        assertNull(cleared.accessCode());
    }
}
