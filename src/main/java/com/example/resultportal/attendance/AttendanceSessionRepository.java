package com.example.resultportal.attendance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {
    boolean existsByOfferingIdAndSessionDateAndSessionNo(Long offeringId, LocalDate sessionDate, int sessionNo);
    List<AttendanceSession> findByOfferingIdOrderBySessionDateDescSessionNoDesc(Long offeringId);
    List<AttendanceSession> findBySessionDateAndOfferingTeacherId(LocalDate sessionDate, Long teacherId);
}
