package com.examease.repository;

import com.examease.entity.Result;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ResultRepository extends JpaRepository<Result, Long> {
    Optional<Result> findByAttemptId(Long attemptId);

    @Query("SELECT r FROM Result r JOIN FETCH r.attempt a JOIN FETCH a.exam e JOIN FETCH a.student s WHERE s.id = :studentId ORDER BY r.evaluatedAt DESC")
    List<Result> findHistoryByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT r FROM Result r JOIN FETCH r.attempt a JOIN FETCH a.exam e JOIN FETCH a.student s WHERE e.id = :examId ORDER BY r.percentage DESC, r.evaluatedAt ASC")
    List<Result> findByExamId(@Param("examId") Long examId);

    @Query("SELECT r FROM Result r JOIN FETCH r.attempt a JOIN FETCH a.exam e JOIN FETCH a.student s ORDER BY r.percentage DESC, r.evaluatedAt ASC")
    List<Result> findAllWithDetails();

    @Query("SELECT AVG(r.percentage) FROM Result r")
    BigDecimal findAveragePercentage();
}
