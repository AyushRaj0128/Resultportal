package com.example.resultportal.attendance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {
    List<AttendanceRecord> findBySessionId(Long sessionId);
    List<AttendanceRecord> findByEnrollmentId(Long enrollmentId);

    @Query("SELECT r FROM AttendanceRecord r JOIN FETCH r.session s JOIN FETCH r.enrollment e JOIN FETCH e.student WHERE s.offering.id = :offeringId")
    List<AttendanceRecord> findByOfferingId(@Param("offeringId") Long offeringId);

    @Query("SELECT r FROM AttendanceRecord r JOIN FETCH r.session s JOIN FETCH r.enrollment e JOIN FETCH e.student WHERE s.offering.id = :offeringId AND s.sessionDate BETWEEN :from AND :to ORDER BY s.sessionDate, s.sessionNo")
    List<AttendanceRecord> findByOfferingIdAndDateRange(@Param("offeringId") Long offeringId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT r FROM AttendanceRecord r JOIN FETCH r.session s JOIN FETCH r.enrollment e JOIN FETCH e.offering o JOIN FETCH o.course WHERE e.student.id = :studentId AND o.semester.id = :semesterId")
    List<AttendanceRecord> findByStudentIdAndSemesterId(@Param("studentId") Long studentId, @Param("semesterId") Long semesterId);
}
