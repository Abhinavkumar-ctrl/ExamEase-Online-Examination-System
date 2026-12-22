package com.examease.repository;

import com.examease.entity.AttemptStatus;
import com.examease.entity.ExamAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {
    Optional<ExamAttempt> findByStudentIdAndExamId(Long studentId, Long examId);
    boolean existsByStudentIdAndExamId(Long studentId, Long examId);
    List<ExamAttempt> findByStudentIdOrderByStartedAtDesc(Long studentId);
    List<ExamAttempt> findByExamIdOrderByStartedAtDesc(Long examId);
    long countByExamId(Long examId);
    long countByStatus(AttemptStatus status);
}
