package com.examease.repository;

import com.examease.entity.Option;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OptionRepository extends JpaRepository<Option, Long> {
    List<Option> findByQuestionIdOrderByIdAsc(Long questionId);
}
