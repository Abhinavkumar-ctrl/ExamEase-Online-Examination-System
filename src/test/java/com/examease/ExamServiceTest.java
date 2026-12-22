package com.examease;

import com.examease.dto.ExamDtos.ExamRequest;
import com.examease.dto.ExamDtos.ExamResponse;
import com.examease.entity.Exam;
import com.examease.entity.User;
import com.examease.exception.BadRequestException;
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
}
