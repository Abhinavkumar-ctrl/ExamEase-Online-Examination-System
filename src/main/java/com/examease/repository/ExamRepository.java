package com.examease.repository;

import com.examease.entity.Exam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByTeacherIdOrderByCreatedAtDesc(Long teacherId);

    @Query("""
        SELECT e FROM Exam e
        WHERE e.teacher.id = :teacherId
          AND (:search IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:published IS NULL OR e.published = :published)
        """)
    Page<Exam> searchTeacherExams(
        @Param("teacherId") Long teacherId,
        @Param("search") String search,
        @Param("published") Boolean published,
        Pageable pageable
    );

    @Query("""
        SELECT e FROM Exam e
        WHERE e.published = true
          AND (:search IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(e.description, '')) LIKE LOWER(CONCAT('%', :search, '%')))
        """)
    Page<Exam> searchPublishedExams(@Param("search") String search, Pageable pageable);

    long countByPublishedTrue();

    boolean existsByAccessCodeIgnoreCase(String accessCode);

    boolean existsByAccessCodeIgnoreCaseAndIdNot(String accessCode, Long id);
}
