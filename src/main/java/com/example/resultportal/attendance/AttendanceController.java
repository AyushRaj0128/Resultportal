package com.example.resultportal.attendance;

import com.example.resultportal.auth.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @GetMapping("/offerings/{id}/attendance/sessions")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<AttendanceDtos.SessionDto> listSessions(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal) {
        return attendanceService.listSessions(id, principal.getUserId(), principal.getRole());
    }

    @PostMapping("/offerings/{id}/attendance/sessions")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceDtos.SessionDto createSession(
            @PathVariable Long id,
            @Valid @RequestBody AttendanceDtos.CreateSessionRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return attendanceService.createSession(id, req, principal.getUserId(), principal.getRole());
    }

    @PutMapping("/attendance/sessions/{sessionId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public AttendanceDtos.SessionDto updateSession(
            @PathVariable Long sessionId,
            @Valid @RequestBody AttendanceDtos.UpdateSessionRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return attendanceService.updateSession(sessionId, req, principal.getUserId(), principal.getRole());
    }

    @GetMapping("/offerings/{id}/attendance/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<AttendanceDtos.OfferingAttendanceSummaryDto> offeringSummary(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return attendanceService.getOfferingSummary(id, principal.getUserId(), principal.getRole());
    }

    @GetMapping("/students/{id}/attendance")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    public List<AttendanceDtos.StudentCourseAttendanceDto> studentAttendance(
            @PathVariable Long id,
            @RequestParam Long semesterId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return attendanceService.getStudentAttendance(id, semesterId, principal.getUserId(), principal.getRole());
    }

    @GetMapping("/reports/attendance/shortage")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<AttendanceDtos.ShortageItemDto> shortageReport(
            @RequestParam Long semesterId,
            @RequestParam(required = false) Long programId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return attendanceService.getShortageReport(semesterId, programId, principal.getUserId(), principal.getRole());
    }
}
