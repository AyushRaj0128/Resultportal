package com.example.resultportal.academic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SemesterRepository extends JpaRepository<Semester, Long> {
    boolean existsByAcademicYearAndTermNumber(String academicYear, int termNumber);
    Optional<Semester> findTopByStatusOrderByEndDateDesc(SemesterStatus status);
}
