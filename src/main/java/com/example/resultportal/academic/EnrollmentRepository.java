package com.example.resultportal.academic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    boolean existsByStudentIdAndOfferingId(Long studentId, Long offeringId);
    Optional<Enrollment> findByStudentIdAndOfferingId(Long studentId, Long offeringId);

    @Query("SELECT e FROM Enrollment e JOIN FETCH e.student s JOIN FETCH e.offering o JOIN FETCH o.course WHERE o.id = :offeringId AND e.status = 'ENROLLED' ORDER BY s.rollNumber")
    List<Enrollment> findEnrolledByOfferingId(@Param("offeringId") Long offeringId);

    @Query("SELECT e FROM Enrollment e JOIN FETCH e.offering o JOIN FETCH o.course JOIN FETCH o.semester WHERE e.student.id = :studentId AND e.status = 'ENROLLED'")
    List<Enrollment> findEnrolledByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT e FROM Enrollment e JOIN FETCH e.offering o JOIN FETCH o.course WHERE e.student.id = :studentId AND o.semester.id = :semesterId AND e.status = 'ENROLLED'")
    List<Enrollment> findEnrolledByStudentIdAndSemesterId(@Param("studentId") Long studentId, @Param("semesterId") Long semesterId);

    @Query("SELECT e FROM Enrollment e JOIN FETCH e.student JOIN FETCH e.offering o JOIN FETCH o.course WHERE o.semester.id = :semesterId AND e.status = 'ENROLLED'")
    List<Enrollment> findAllEnrolledBySemesterId(@Param("semesterId") Long semesterId);
}
