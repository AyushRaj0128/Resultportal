package com.example.resultportal.attendance;

import com.example.resultportal.academic.*;
import com.example.resultportal.audit.AuditService;
import com.example.resultportal.common.*;
import com.example.resultportal.grading.SettingsService;
import com.example.resultportal.marks.MarksService;
import com.example.resultportal.student.Student;
import com.example.resultportal.student.StudentRepository;
import com.example.resultportal.teacher.Teacher;
import com.example.resultportal.teacher.TeacherRepository;
import com.example.resultportal.user.Role;
import com.example.resultportal.user.User;
import com.example.resultportal.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final MarksService marksService;
    private final SettingsService settingsService;
    private final AuditService auditService;

    @Transactional
    public AttendanceDtos.SessionDto createSession(Long offeringId, AttendanceDtos.CreateSessionRequest req, Long userId, Role role) {
        CourseOffering offering = marksService.getOfferingAndCheckAccess(offeringId, userId, role);
        LocalDate date = req.sessionDate();
        if (date.isAfter(LocalDate.now())) {
            throw new BadRequestException("Attendance date cannot be in the future");
        }
        Semester sem = offering.getSemester();
        if (date.isBefore(sem.getStartDate()) || date.isAfter(sem.getEndDate())) {
            throw new BadRequestException("Attendance date must be within semester dates (" + sem.getStartDate() + " to " + sem.getEndDate() + ")");
        }
        if (sessionRepository.existsByOfferingIdAndSessionDateAndSessionNo(offeringId, date, req.sessionNo())) {
            throw new ConflictException("Attendance session already exists for this date and session number");
        }

        User actor = userRepository.getReferenceById(userId);
        AttendanceSession session = sessionRepository.save(AttendanceSession.builder()
                .offering(offering)
                .sessionDate(date)
                .sessionNo(req.sessionNo())
                .topic(req.topic())
                .takenBy(actor)
                .build());

        for (AttendanceDtos.RecordItem item : req.records()) {
            Enrollment en = enrollmentRepository.findById(item.enrollmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found: " + item.enrollmentId()));
            recordRepository.save(AttendanceRecord.builder()
                    .session(session)
                    .enrollment(en)
                    .status(item.status())
                    .build());
        }
        auditService.log(userId, "CREATE_ATTENDANCE", "ATTENDANCE_SESSION", session.getId(), Map.of("offeringId", offeringId, "date", date.toString()));
        return AttendanceDtos.SessionDto.from(session);
    }

    @Transactional
    public AttendanceDtos.SessionDto updateSession(Long sessionId, AttendanceDtos.UpdateSessionRequest req, Long userId, Role role) {
        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found"));
        marksService.getOfferingAndCheckAccess(session.getOffering().getId(), userId, role);

        if (role == Role.TEACHER) {
            int windowDays = settingsService.getInt("attendance.edit_window_days", 7);
            long daysOld = ChronoUnit.DAYS.between(session.getSessionDate(), LocalDate.now());
            if (daysOld > windowDays) {
                throw new ForbiddenException("Teachers can only edit attendance within " + windowDays + " days");
            }
        }
        if (req.topic() != null) session.setTopic(req.topic());
        sessionRepository.save(session);

        Map<Long, AttendanceRecord> existingByEnrollment = new HashMap<>();
        recordRepository.findBySessionId(sessionId).forEach(r -> existingByEnrollment.put(r.getEnrollment().getId(), r));

        for (AttendanceDtos.RecordItem item : req.records()) {
            AttendanceRecord rec = existingByEnrollment.get(item.enrollmentId());
            if (rec != null) {
                rec.setStatus(item.status());
                recordRepository.save(rec);
            } else {
                Enrollment en = enrollmentRepository.findById(item.enrollmentId())
                        .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found"));
                recordRepository.save(AttendanceRecord.builder().session(session).enrollment(en).status(item.status()).build());
            }
        }
        auditService.log(userId, "UPDATE_ATTENDANCE", "ATTENDANCE_SESSION", sessionId, Map.of("count", req.records().size()));
        return AttendanceDtos.SessionDto.from(session);
    }

    @Transactional(readOnly = true)
    public List<AttendanceDtos.SessionDto> listSessions(Long offeringId, Long userId, Role role) {
        marksService.getOfferingAndCheckAccess(offeringId, userId, role);
        return sessionRepository.findByOfferingIdOrderBySessionDateDescSessionNoDesc(offeringId)
                .stream().map(AttendanceDtos.SessionDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceDtos.OfferingAttendanceSummaryDto> getOfferingSummary(Long offeringId, Long userId, Role role) {
        marksService.getOfferingAndCheckAccess(offeringId, userId, role);
        BigDecimal threshold = settingsService.getDecimal("attendance.min_percent", "75");
        List<Enrollment> enrollments = enrollmentRepository.findEnrolledByOfferingId(offeringId);
        List<AttendanceRecord> records = recordRepository.findByOfferingId(offeringId);

        Map<Long, List<AttendanceRecord>> byEnrollment = new HashMap<>();
        records.forEach(r -> byEnrollment.computeIfAbsent(r.getEnrollment().getId(), k -> new ArrayList<>()).add(r));

        return enrollments.stream().map(e -> {
            List<AttendanceRecord> list = byEnrollment.getOrDefault(e.getId(), List.of());
            AttendanceCalc calc = calculatePercentage(list);
            boolean shortage = calc.denominator() > 0 && calc.percentage().compareTo(threshold) < 0;
            return new AttendanceDtos.OfferingAttendanceSummaryDto(
                    e.getId(), e.getStudent().getId(), e.getStudent().getRollNumber(),
                    e.getStudent().getFirstName() + " " + e.getStudent().getLastName(),
                    calc.denominator(), calc.presentOrLate(), calc.onLeave(), calc.percentage(), shortage
            );
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceDtos.StudentCourseAttendanceDto> getStudentAttendance(Long studentId, Long semesterId, Long userId, Role role) {
        Student student = studentRepository.findByIdAndDeletedAtIsNull(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (role == Role.STUDENT && !student.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Students can only view their own attendance");
        }
        BigDecimal threshold = settingsService.getDecimal("attendance.min_percent", "75");
        List<Enrollment> enrollments = enrollmentRepository.findEnrolledByStudentIdAndSemesterId(studentId, semesterId);
        List<AttendanceRecord> records = recordRepository.findByStudentIdAndSemesterId(studentId, semesterId);

        Map<Long, List<AttendanceRecord>> byEnrollment = new HashMap<>();
        records.forEach(r -> byEnrollment.computeIfAbsent(r.getEnrollment().getId(), k -> new ArrayList<>()).add(r));

        return enrollments.stream().map(e -> {
            AttendanceCalc calc = calculatePercentage(byEnrollment.getOrDefault(e.getId(), List.of()));
            boolean shortage = calc.denominator() > 0 && calc.percentage().compareTo(threshold) < 0;
            return new AttendanceDtos.StudentCourseAttendanceDto(
                    e.getOffering().getId(), e.getOffering().getCourse().getCode(), e.getOffering().getCourse().getTitle(),
                    calc.denominator(), calc.presentOrLate(), calc.onLeave(), calc.percentage(), shortage
            );
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceDtos.ShortageItemDto> getShortageReport(Long semesterId, Long programId, Long userId, Role role) {
        BigDecimal threshold = settingsService.getDecimal("attendance.min_percent", "75");
        Long teacherId = null;
        if (role == Role.TEACHER) {
            Teacher t = teacherRepository.findByUserIdAndDeletedAtIsNull(userId)
                    .orElseThrow(() -> new ForbiddenException("Teacher profile not found"));
            teacherId = t.getId();
        }
        List<Enrollment> enrollments = enrollmentRepository.findAllEnrolledBySemesterId(semesterId);
        List<AttendanceDtos.ShortageItemDto> result = new ArrayList<>();
        for (Enrollment e : enrollments) {
            if (programId != null && !e.getOffering().getProgram().getId().equals(programId)) continue;
            if (teacherId != null && !e.getOffering().getTeacher().getId().equals(teacherId)) continue;
            AttendanceCalc calc = calculatePercentage(recordRepository.findByEnrollmentId(e.getId()));
            if (calc.denominator() > 0 && calc.percentage().compareTo(threshold) < 0) {
                result.add(new AttendanceDtos.ShortageItemDto(
                        e.getStudent().getId(), e.getStudent().getRollNumber(),
                        e.getStudent().getFirstName() + " " + e.getStudent().getLastName(),
                        e.getOffering().getCourse().getCode(), e.getOffering().getCourse().getTitle(),
                        calc.percentage()
                ));
            }
        }
        return result;
    }

    public record AttendanceCalc(int denominator, int presentOrLate, int onLeave, BigDecimal percentage) {}

    public AttendanceCalc calculatePercentage(List<AttendanceRecord> records) {
        int presentOrLate = 0;
        int onLeave = 0;
        int denominator = 0;
        for (AttendanceRecord r : records) {
            if (r.getStatus() == AttendanceStatus.ON_LEAVE) {
                onLeave++;
            } else {
                denominator++;
                if (r.getStatus() == AttendanceStatus.PRESENT || r.getStatus() == AttendanceStatus.LATE) {
                    presentOrLate++;
                }
            }
        }
        BigDecimal pct = denominator == 0
                ? new BigDecimal("100.00")
                : BigDecimal.valueOf(presentOrLate * 100.0).divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
        return new AttendanceCalc(denominator, presentOrLate, onLeave, pct);
    }
}
