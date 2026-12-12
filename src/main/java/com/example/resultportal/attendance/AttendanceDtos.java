package com.example.resultportal.attendance;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class AttendanceDtos {
    public record RecordItem(@NotNull Long enrollmentId, @NotNull AttendanceStatus status) {}

    public record CreateSessionRequest(
            @NotNull LocalDate sessionDate,
            @Min(1) int sessionNo,
            @Size(max = 200) String topic,
            @NotEmpty @Valid List<RecordItem> records
    ) {}

    public record UpdateSessionRequest(
            @Size(max = 200) String topic,
            @NotEmpty @Valid List<RecordItem> records
    ) {}

    public record SessionDto(Long id, Long offeringId, LocalDate sessionDate, int sessionNo, String topic) {
        public static SessionDto from(AttendanceSession s) {
            return new SessionDto(s.getId(), s.getOffering().getId(), s.getSessionDate(), s.getSessionNo(), s.getTopic());
        }
    }

    public record OfferingAttendanceSummaryDto(
            Long enrollmentId, Long studentId, String rollNumber, String studentName,
            int totalSessions, int presentOrLate, int onLeave, BigDecimal percentage, boolean shortage
    ) {}

    public record StudentCourseAttendanceDto(
            Long offeringId, String courseCode, String courseTitle,
            int totalSessions, int presentOrLate, int onLeave, BigDecimal percentage, boolean shortage
    ) {}

    public record ShortageItemDto(
            Long studentId, String rollNumber, String studentName,
            String courseCode, String courseTitle, BigDecimal percentage
    ) {}
}
