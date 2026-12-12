package com.example.resultportal.grading;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseResultRepository extends JpaRepository<CourseResult, Long> {
    Optional<CourseResult> findByEnrollmentId(Long enrollmentId);

    @Query("SELECT cr FROM CourseResult cr JOIN FETCH cr.enrollment e JOIN FETCH e.offering o JOIN FETCH o.course WHERE e.student.id = :studentId AND o.semester.id = :semesterId")
    List<CourseResult> findByStudentIdAndSemesterId(@Param("studentId") Long studentId, @Param("semesterId") Long semesterId);

    @Query("SELECT cr FROM CourseResult cr JOIN FETCH cr.enrollment e JOIN FETCH e.offering o JOIN FETCH o.course WHERE e.student.id = :studentId AND cr.superseded = false AND cr.status <> 'INCOMPLETE'")
    List<CourseResult> findActiveProcessedByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT cr FROM CourseResult cr JOIN FETCH cr.enrollment e JOIN FETCH e.student WHERE e.offering.id = :offeringId")
    List<CourseResult> findByOfferingId(@Param("offeringId") Long offeringId);
}
