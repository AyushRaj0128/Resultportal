package com.example.resultportal.grading;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SemesterResultRepository extends JpaRepository<SemesterResult, Long> {
    Optional<SemesterResult> findByStudentIdAndSemesterId(Long studentId, Long semesterId);
    List<SemesterResult> findByStudentIdOrderBySemesterTermNumberAsc(Long studentId);

    @Query("SELECT sr FROM SemesterResult sr JOIN FETCH sr.student s JOIN FETCH s.program WHERE sr.semester.id = :semesterId AND (:programId IS NULL OR s.program.id = :programId) AND (:status IS NULL OR sr.status = :status) ORDER BY s.rollNumber")
    List<SemesterResult> findBySemesterFiltered(@Param("semesterId") Long semesterId, @Param("programId") Long programId, @Param("status") ResultStatus status);

    @Query("SELECT sr FROM SemesterResult sr JOIN FETCH sr.student s WHERE sr.semester.id = :semesterId AND s.program.id = :programId AND sr.status = 'PASS' ORDER BY sr.sgpa DESC, s.rollNumber ASC")
    List<SemesterResult> findToppers(@Param("semesterId") Long semesterId, @Param("programId") Long programId);

    long countBySemesterIdAndStatus(Long semesterId, ResultStatus status);
    long countBySemesterId(Long semesterId);
}
