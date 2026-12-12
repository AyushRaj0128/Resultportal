package com.example.resultportal.marks;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MarkRepository extends JpaRepository<Mark, Long> {
    Optional<Mark> findByEnrollmentIdAndComponentId(Long enrollmentId, Long componentId);
    List<Mark> findByEnrollmentId(Long enrollmentId);

    @Query("SELECT m FROM Mark m JOIN FETCH m.enrollment e JOIN FETCH e.student JOIN FETCH m.component WHERE e.offering.id = :offeringId")
    List<Mark> findByOfferingId(@Param("offeringId") Long offeringId);

    @Query("SELECT m FROM Mark m JOIN FETCH m.component JOIN FETCH m.enrollment e JOIN FETCH e.offering o JOIN FETCH o.course WHERE e.student.id = :studentId AND o.semester.id = :semesterId")
    List<Mark> findByStudentIdAndSemesterId(@Param("studentId") Long studentId, @Param("semesterId") Long semesterId);
}
