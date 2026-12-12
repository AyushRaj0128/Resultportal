package com.example.resultportal.grading;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GradeSchemeRepository extends JpaRepository<GradeScheme, Long> {
    List<GradeScheme> findAllByOrderByMinPercentDesc();
}
