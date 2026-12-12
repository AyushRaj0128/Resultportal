package com.example.resultportal.grading;

import com.example.resultportal.academic.*;
import com.example.resultportal.attendance.*;
import com.example.resultportal.audit.AuditService;
import com.example.resultportal.common.*;
import com.example.resultportal.marks.*;
import com.example.resultportal.student.Student;
import com.example.resultportal.student.StudentRepository;
import com.example.resultportal.user.Role;
import com.example.resultportal.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResultService {

    private final SemesterRepository semesterRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssessmentComponentRepository componentRepository;
    private final MarkRepository markRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendanceService attendanceService;
    private final CourseResultRepository courseResultRepository;
    private final SemesterResultRepository semesterResultRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final GradingEngine gradingEngine;
    private final SettingsService settingsService;
    private final AuditService auditService;

    @Transactional
    public ResultDtos.ProcessSummaryDto processSemesterResults(Long semesterId, Long actorUserId) {
        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found"));

        List<Enrollment> enrollments = enrollmentRepository.findAllEnrolledBySemesterId(semesterId);
        Map<Long, List<Enrollment>> byStudent = enrollments.stream()
                .collect(Collectors.groupingBy(e -> e.getStudent().getId(), LinkedHashMap::new, Collectors.toList()));

        List<GradeScheme> schemes = settingsService.getGradeScheme();
        BigDecimal minOverall = settingsService.getDecimal("pass.min_overall_percent", "40");
        BigDecimal minFinal = settingsService.getDecimal("pass.min_final_exam_percent", "35");
        BigDecimal minAtt = settingsService.getDecimal("attendance.min_percent", "75");
        boolean detainOnShortage = settingsService.getBoolean("attendance.detain_on_shortage", false);

        // Cache components by offeringId
        Map<Long, List<AssessmentComponent>> compsByOffering = new HashMap<>();
        int passed = 0, failed = 0, detained = 0, incomplete = 0;
        List<ResultDtos.IncompleteStudentDto> incompleteList = new ArrayList<>();
        List<SemesterResult> allSemResults = new ArrayList<>();

        for (var entry : byStudent.entrySet()) {
            Student student = entry.getValue().get(0).getStudent();
            List<String> incompleteCourses = new ArrayList<>();
            List<GradingEngine.CourseCreditPoint> semItems = new ArrayList<>();
            List<ResultStatus> courseStatuses = new ArrayList<>();
            BigDecimal totalCredits = BigDecimal.ZERO;
            BigDecimal earnedCredits = BigDecimal.ZERO;

            for (Enrollment en : entry.getValue()) {
                Long offId = en.getOffering().getId();
                List<AssessmentComponent> comps = compsByOffering.computeIfAbsent(offId, componentRepository::findByOfferingIdOrderByIdAsc);
                Map<Long, Mark> marksMap = markRepository.findByEnrollmentId(en.getId()).stream()
                        .collect(Collectors.toMap(m -> m.getComponent().getId(), m -> m));
                var attCalc = attendanceService.calculatePercentage(attendanceRecordRepository.findByEnrollmentId(en.getId()));
                BigDecimal attPct = attCalc.denominator() > 0 ? attCalc.percentage() : null;

                var eval = gradingEngine.evaluateCourse(comps, marksMap, attPct, detainOnShortage, minAtt, minOverall, minFinal, schemes);

                CourseResult cr = courseResultRepository.findByEnrollmentId(en.getId()).orElse(new CourseResult());
                cr.setEnrollment(en);
                cr.setTotalPercent(eval.totalPercent());
                cr.setLetterGrade(eval.letterGrade());
                cr.setGradePoints(eval.gradePoints());
                cr.setAttendancePercent(attPct);
                cr.setStatus(eval.status());
                cr.setProcessedAt(LocalDateTime.now());
                courseResultRepository.save(cr);

                BigDecimal credits = en.getOffering().getCourse().getCredits();
                courseStatuses.add(eval.status());
                if (eval.status() == ResultStatus.INCOMPLETE) {
                    incompleteCourses.add(en.getOffering().getCourse().getCode());
                } else {
                    totalCredits = totalCredits.add(credits);
                    if (eval.status() == ResultStatus.PASS) {
                        earnedCredits = earnedCredits.add(credits);
                    }
                    semItems.add(new GradingEngine.CourseCreditPoint(credits, eval.gradePoints(), eval.status()));
                }
            }

            ResultStatus semStatus = gradingEngine.determineSemesterStatus(courseStatuses);
            BigDecimal sgpa = gradingEngine.calculateGpa(semItems);

            // CGPA across all active processed courses of this student
            List<GradingEngine.CourseCreditPoint> allActiveItems = courseResultRepository.findActiveProcessedByStudentId(student.getId())
                    .stream()
                    .map(cr -> new GradingEngine.CourseCreditPoint(
                            cr.getEnrollment().getOffering().getCourse().getCredits(),
                            cr.getGradePoints(),
                            cr.getStatus()))
                    .toList();
            BigDecimal cgpa = gradingEngine.calculateGpa(allActiveItems);

            SemesterResult sr = semesterResultRepository.findByStudentIdAndSemesterId(student.getId(), semesterId)
                    .orElse(new SemesterResult());
            sr.setStudent(student);
            sr.setSemester(semester);
            sr.setTotalCredits(totalCredits);
            sr.setEarnedCredits(earnedCredits);
            sr.setSgpa(sgpa);
            sr.setCgpa(cgpa);
            sr.setStatus(semStatus);
            sr.setRankInProgram(null);
            sr.setProcessedAt(LocalDateTime.now());
            allSemResults.add(semesterResultRepository.save(sr));

            switch (semStatus) {
                case PASS -> passed++;
                case FAIL -> failed++;
                case DETAINED -> detained++;
                default -> {
                    incomplete++;
                    incompleteList.add(new ResultDtos.IncompleteStudentDto(
                            student.getId(), student.getRollNumber(),
                            student.getFirstName() + " " + student.getLastName(), incompleteCourses));
                }
            }
        }

        // Compute competition ranks per program for PASS students
        Map<Long, List<SemesterResult>> passByProgram = allSemResults.stream()
                .filter(sr -> sr.getStatus() == ResultStatus.PASS)
                .collect(Collectors.groupingBy(sr -> sr.getStudent().getProgram().getId()));

        for (List<SemesterResult> progResults : passByProgram.values()) {
            progResults.sort(Comparator.comparing(SemesterResult::getSgpa).reversed());
            List<Integer> ranks = gradingEngine.computeCompetitionRanks(progResults.stream().map(SemesterResult::getSgpa).toList());
            for (int i = 0; i < progResults.size(); i++) {
                progResults.get(i).setRankInProgram(ranks.get(i));
                semesterResultRepository.save(progResults.get(i));
            }
        }

        auditService.log(actorUserId, "PROCESS_RESULTS", "SEMESTER", semesterId,
                Map.of("processed", byStudent.size(), "passed", passed, "failed", failed, "incomplete", incomplete));

        return new ResultDtos.ProcessSummaryDto(semesterId, byStudent.size(), passed, failed, detained, incomplete, incompleteList);
    }

    @Transactional(readOnly = true)
    public List<ResultDtos.SemesterResultDto> getSemesterResults(Long semesterId, Long programId, ResultStatus status) {
        return semesterResultRepository.findBySemesterFiltered(semesterId, programId, status).stream()
                .map(sr -> toDto(sr, courseResultRepository.findByStudentIdAndSemesterId(sr.getStudent().getId(), semesterId)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ResultDtos.SemesterResultDto> getStudentResults(Long studentId, Long userId, Role role) {
        Student student = studentRepository.findByIdAndDeletedAtIsNull(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (role == Role.STUDENT && !student.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Students can only view their own results");
        }
        return semesterResultRepository.findByStudentIdOrderBySemesterTermNumberAsc(studentId).stream()
                .filter(sr -> role != Role.STUDENT || sr.getSemester().getStatus() == SemesterStatus.PUBLISHED)
                .map(sr -> toDto(sr, courseResultRepository.findByStudentIdAndSemesterId(studentId, sr.getSemester().getId())))
                .toList();
    }

    @Transactional
    public ResultDtos.SemesterResultDto revaluateMark(Long markId, ResultDtos.RevaluateRequest req, Long actorUserId) {
        Mark mark = markRepository.findById(markId)
                .orElseThrow(() -> new ResourceNotFoundException("Mark not found"));
        AssessmentComponent comp = mark.getComponent();
        if (req.absent()) {
            if (req.marksObtained() != null) throw new BadRequestException("marksObtained must be null when absent");
        } else {
            if (req.marksObtained() == null || req.marksObtained().compareTo(BigDecimal.ZERO) < 0 || req.marksObtained().compareTo(comp.getMaxMarks()) > 0) {
                throw new BadRequestException("Invalid marks for component " + comp.getName());
            }
        }
        String oldVal = mark.isAbsent() ? "ABSENT" : String.valueOf(mark.getMarksObtained());
        mark.setAbsent(req.absent());
        mark.setMarksObtained(req.absent() ? null : req.marksObtained());
        mark.setEnteredBy(userRepository.getReferenceById(actorUserId));
        markRepository.save(mark);

        String newVal = mark.isAbsent() ? "ABSENT" : String.valueOf(mark.getMarksObtained());
        auditService.log(actorUserId, "REVALUATE_MARK", "MARK", markId,
                Map.of("old", oldVal, "new", newVal, "reason", req.reason()));

        Long semesterId = mark.getEnrollment().getOffering().getSemester().getId();
        Long studentId = mark.getEnrollment().getStudent().getId();
        processSemesterResults(semesterId, actorUserId);

        SemesterResult sr = semesterResultRepository.findByStudentIdAndSemesterId(studentId, semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester result not found"));
        return toDto(sr, courseResultRepository.findByStudentIdAndSemesterId(studentId, semesterId));
    }

    @Transactional(readOnly = true)
    public List<ResultDtos.TopperDto> getToppers(Long semesterId, Long programId, int limit) {
        List<SemesterResult> list = semesterResultRepository.findToppers(semesterId, programId);
        List<Integer> ranks = gradingEngine.computeCompetitionRanks(list.stream().map(SemesterResult::getSgpa).toList());
        List<ResultDtos.TopperDto> result = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, list.size()); i++) {
            SemesterResult sr = list.get(i);
            result.add(new ResultDtos.TopperDto(
                    ranks.get(i), sr.getStudent().getId(), sr.getStudent().getRollNumber(),
                    sr.getStudent().getFirstName() + " " + sr.getStudent().getLastName(),
                    sr.getSgpa(), sr.getCgpa()
            ));
        }
        return result;
    }

    private ResultDtos.SemesterResultDto toDto(SemesterResult sr, List<CourseResult> courseResults) {
        List<ResultDtos.CourseResultDto> courses = courseResults.stream()
                .map(cr -> new ResultDtos.CourseResultDto(
                        cr.getEnrollment().getOffering().getId(),
                        cr.getEnrollment().getOffering().getCourse().getCode(),
                        cr.getEnrollment().getOffering().getCourse().getTitle(),
                        cr.getEnrollment().getOffering().getCourse().getCredits(),
                        cr.getTotalPercent(), cr.getLetterGrade(), cr.getGradePoints(),
                        cr.getAttendancePercent(), cr.getStatus()
                )).toList();

        return new ResultDtos.SemesterResultDto(
                sr.getId(), sr.getStudent().getId(), sr.getStudent().getRollNumber(),
                sr.getStudent().getFirstName() + " " + sr.getStudent().getLastName(),
                sr.getStudent().getProgram().getCode(),
                sr.getSemester().getId(), sr.getSemester().getAcademicYear(),
                sr.getSemester().getTermNumber(), sr.getSemester().getStatus().name(),
                sr.getTotalCredits(), sr.getEarnedCredits(), sr.getSgpa(), sr.getCgpa(),
                sr.getStatus(), sr.getRankInProgram(), sr.getProcessedAt(), courses
        );
    }
}
