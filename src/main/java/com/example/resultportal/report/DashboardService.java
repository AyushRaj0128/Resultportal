package com.example.resultportal.report;

import com.example.resultportal.academic.*;
import com.example.resultportal.attendance.*;
import com.example.resultportal.common.ResourceNotFoundException;
import com.example.resultportal.grading.*;
import com.example.resultportal.marks.*;
import com.example.resultportal.student.*;
import com.example.resultportal.teacher.*;
import com.example.resultportal.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final SemesterResultRepository semesterResultRepository;
    private final CourseOfferingRepository offeringRepository;
    private final AssessmentComponentRepository componentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final MarkRepository markRepository;
    private final AttendanceSessionRepository attendanceSessionRepository;
    private final AttendanceService attendanceService;
    private final ResultService resultService;

    public record AdminDashboardDto(
            long totalStudents, long totalTeachers, long totalCourses,
            BigDecimal latestPassPercentage, long attendanceShortageCount, long pendingResultsCount
    ) {}

    public record TeacherDashboardDto(
            int assignedOfferingsCount, List<AcademicDtos.OfferingDto> offerings,
            int pendingMarksOfferingsCount, int todayAttendanceSessionsCount
    ) {}

    public record StudentDashboardDto(
            Long studentId, String rollNumber, String fullName,
            BigDecimal currentSgpa, BigDecimal currentCgpa,
            List<AttendanceDtos.StudentCourseAttendanceDto> attendance,
            List<ResultDtos.SemesterResultDto> publishedResults
    ) {}

    @Transactional(readOnly = true)
    public AdminDashboardDto getAdminDashboard() {
        long students = studentRepository.countByDeletedAtIsNull();
        long teachers = teacherRepository.countByDeletedAtIsNull();
        long courses = courseRepository.findAllByDeletedAtIsNull(org.springframework.data.domain.Pageable.unpaged()).getTotalElements();

        BigDecimal passPct = BigDecimal.ZERO;
        var latestPublished = semesterRepository.findTopByStatusOrderByEndDateDesc(SemesterStatus.PUBLISHED);
        if (latestPublished.isPresent()) {
            Long semId = latestPublished.get().getId();
            long totalRes = semesterResultRepository.countBySemesterId(semId);
            long passRes = semesterResultRepository.countBySemesterIdAndStatus(semId, ResultStatus.PASS);
            if (totalRes > 0) {
                passPct = BigDecimal.valueOf(passRes * 100.0).divide(BigDecimal.valueOf(totalRes), 2, RoundingMode.HALF_UP);
            }
        }

        long shortageCount = 0;
        long pendingResults = 0;
        for (Semester s : semesterRepository.findAll()) {
            if (s.getStatus() == SemesterStatus.OPEN) {
                shortageCount += attendanceService.getShortageReport(s.getId(), null, null, Role.ADMIN).size();
                if (semesterResultRepository.countBySemesterId(s.getId()) == 0) {
                    pendingResults++;
                }
            }
        }

        return new AdminDashboardDto(students, teachers, courses, passPct, shortageCount, pendingResults);
    }

    @Transactional(readOnly = true)
    public TeacherDashboardDto getTeacherDashboard(Long userId) {
        Teacher teacher = teacherRepository.findByUserIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher profile not found"));
        List<CourseOffering> offerings = offeringRepository.findDetailedByTeacherId(teacher.getId());
        int pendingMarks = 0;
        for (CourseOffering o : offerings) {
            int comps = componentRepository.findByOfferingIdOrderByIdAsc(o.getId()).size();
            int enrolled = enrollmentRepository.findEnrolledByOfferingId(o.getId()).size();
            int entered = markRepository.findByOfferingId(o.getId()).size();
            if (comps == 0 || entered < comps * enrolled) {
                pendingMarks++;
            }
        }
        int todaySessions = attendanceSessionRepository.findBySessionDateAndOfferingTeacherId(LocalDate.now(), teacher.getId()).size();
        return new TeacherDashboardDto(
                offerings.size(),
                offerings.stream().map(AcademicDtos.OfferingDto::from).toList(),
                pendingMarks,
                todaySessions
        );
    }

    @Transactional(readOnly = true)
    public StudentDashboardDto getStudentDashboard(Long userId) {
        Student student = studentRepository.findByUserIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        List<ResultDtos.SemesterResultDto> results = resultService.getStudentResults(student.getId(), userId, Role.STUDENT);
        BigDecimal sgpa = results.isEmpty() ? BigDecimal.ZERO : results.get(results.size() - 1).sgpa();
        BigDecimal cgpa = results.isEmpty() ? BigDecimal.ZERO : results.get(results.size() - 1).cgpa();

        List<AttendanceDtos.StudentCourseAttendanceDto> attendance = List.of();
        var openSem = semesterRepository.findTopByStatusOrderByEndDateDesc(SemesterStatus.OPEN)
                .or(() -> semesterRepository.findTopByStatusOrderByEndDateDesc(SemesterStatus.PUBLISHED));
        if (openSem.isPresent()) {
            attendance = attendanceService.getStudentAttendance(student.getId(), openSem.get().getId(), userId, Role.STUDENT);
        }

        return new StudentDashboardDto(
                student.getId(), student.getRollNumber(),
                student.getFirstName() + " " + student.getLastName(),
                sgpa, cgpa, attendance, results
        );
    }
}
