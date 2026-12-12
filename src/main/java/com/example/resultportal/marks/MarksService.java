package com.example.resultportal.marks;

import com.example.resultportal.academic.*;
import com.example.resultportal.audit.AuditService;
import com.example.resultportal.common.*;
import com.example.resultportal.grading.GradingEngine;
import com.example.resultportal.grading.ResultStatus;
import com.example.resultportal.grading.SettingsService;
import com.example.resultportal.student.Student;
import com.example.resultportal.student.StudentRepository;
import com.example.resultportal.teacher.Teacher;
import com.example.resultportal.teacher.TeacherRepository;
import com.example.resultportal.user.Role;
import com.example.resultportal.user.User;
import com.example.resultportal.user.UserRepository;
import com.opencsv.CSVReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MarksService {

    private final AssessmentComponentRepository componentRepository;
    private final MarkRepository markRepository;
    private final CourseOfferingRepository offeringRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final GradingEngine gradingEngine;
    private final SettingsService settingsService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<MarksDtos.ComponentDto> listComponents(Long offeringId, Long userId, Role role) {
        CourseOffering offering = getOfferingAndCheckAccess(offeringId, userId, role);
        return componentRepository.findByOfferingIdOrderByIdAsc(offering.getId())
                .stream().map(MarksDtos.ComponentDto::from).toList();
    }

    @Transactional
    public MarksDtos.ComponentDto addComponent(Long offeringId, MarksDtos.ComponentRequest req, Long userId, Role role) {
        CourseOffering offering = getOfferingAndCheckAccess(offeringId, userId, role);
        if (offering.getSemester().getStatus() != SemesterStatus.OPEN && role != Role.ADMIN) {
            throw new ForbiddenException("Cannot modify components when semester is not OPEN");
        }
        if (componentRepository.existsByOfferingIdAndName(offeringId, req.name().trim())) {
            throw new ConflictException("Component already exists: " + req.name());
        }
        BigDecimal existingWeight = componentRepository.findByOfferingIdOrderByIdAsc(offeringId).stream()
                .map(AssessmentComponent::getWeightage)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (existingWeight.add(req.weightage()).compareTo(new BigDecimal("100.00")) > 0) {
            throw new BadRequestException("Total weightage cannot exceed 100%");
        }
        AssessmentComponent comp = componentRepository.save(AssessmentComponent.builder()
                .offering(offering)
                .name(req.name().trim())
                .maxMarks(req.maxMarks())
                .weightage(req.weightage())
                .finalExam(req.finalExam())
                .build());
        return MarksDtos.ComponentDto.from(comp);
    }

    @Transactional(readOnly = true)
    public MarksDtos.OfferingMarksGridDto getMarksGrid(Long offeringId, Long userId, Role role) {
        CourseOffering offering = getOfferingAndCheckAccess(offeringId, userId, role);
        List<MarksDtos.ComponentDto> comps = componentRepository.findByOfferingIdOrderByIdAsc(offeringId)
                .stream().map(MarksDtos.ComponentDto::from).toList();
        List<Enrollment> enrollments = enrollmentRepository.findEnrolledByOfferingId(offeringId);
        List<Mark> allMarks = markRepository.findByOfferingId(offeringId);

        Map<Long, Map<Long, MarksDtos.MarkCellDto>> byEnrollment = new HashMap<>();
        for (Mark m : allMarks) {
            byEnrollment.computeIfAbsent(m.getEnrollment().getId(), k -> new HashMap<>())
                    .put(m.getComponent().getId(), new MarksDtos.MarkCellDto(m.getId(), m.getComponent().getId(), m.getMarksObtained(), m.isAbsent(), m.getVersion()));
        }

        List<MarksDtos.StudentMarksRowDto> rows = enrollments.stream()
                .map(e -> new MarksDtos.StudentMarksRowDto(
                        e.getId(), e.getStudent().getId(), e.getStudent().getRollNumber(),
                        e.getStudent().getFirstName() + " " + e.getStudent().getLastName(),
                        byEnrollment.getOrDefault(e.getId(), Map.of())
                ))
                .toList();

        return new MarksDtos.OfferingMarksGridDto(offeringId, offering.getCourse().getCode(), offering.getCourse().getTitle(), comps, rows);
    }

    @Transactional
    public void saveBulkMarks(Long offeringId, MarksDtos.BulkMarksRequest req, Long userId, Role role) {
        CourseOffering offering = getOfferingAndCheckAccess(offeringId, userId, role);
        SemesterStatus semStatus = offering.getSemester().getStatus();
        if (semStatus != SemesterStatus.OPEN) {
            if (role != Role.ADMIN) {
                throw new ForbiddenException("Teachers cannot edit marks when semester is " + semStatus);
            }
            if (req.reason() == null || req.reason().isBlank()) {
                throw new BadRequestException("Reason is mandatory when Admin edits marks in a " + semStatus + " semester");
            }
        }

        List<AssessmentComponent> components = componentRepository.findByOfferingIdOrderByIdAsc(offeringId);
        BigDecimal totalWeight = components.stream().map(AssessmentComponent::getWeightage).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalWeight.compareTo(new BigDecimal("100.00")) != 0) {
            throw new BadRequestException("Component weightages for this offering must sum to 100% before marks entry (current: " + totalWeight + "%)");
        }

        Map<Long, AssessmentComponent> compMap = new HashMap<>();
        components.forEach(c -> compMap.put(c.getId(), c));
        User actor = userRepository.getReferenceById(userId);

        for (MarksDtos.MarkEntryItem item : req.entries()) {
            AssessmentComponent comp = compMap.get(item.componentId());
            if (comp == null) throw new BadRequestException("Component " + item.componentId() + " does not belong to offering " + offeringId);
            Enrollment enrollment = enrollmentRepository.findById(item.enrollmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found: " + item.enrollmentId()));
            if (!enrollment.getOffering().getId().equals(offeringId)) {
                throw new BadRequestException("Enrollment does not belong to offering " + offeringId);
            }

            if (item.absent()) {
                if (item.marksObtained() != null) {
                    throw new BadRequestException("marksObtained must be null when absent is true");
                }
            } else {
                if (item.marksObtained() == null
                        || item.marksObtained().compareTo(BigDecimal.ZERO) < 0
                        || item.marksObtained().compareTo(comp.getMaxMarks()) > 0
                        || item.marksObtained().scale() > 2) {
                    throw new BadRequestException("Invalid marks for component " + comp.getName() + ": must be 0.." + comp.getMaxMarks() + " with at most 2 decimals");
                }
            }

            Optional<Mark> existingOpt = markRepository.findByEnrollmentIdAndComponentId(enrollment.getId(), comp.getId());
            Mark mark;
            String oldVal = "null";
            if (existingOpt.isPresent()) {
                mark = existingOpt.get();
                if (item.version() != null && !item.version().equals(mark.getVersion())) {
                    throw new ConflictException("Marks were modified concurrently for enrollment " + enrollment.getId());
                }
                oldVal = mark.isAbsent() ? "ABSENT" : String.valueOf(mark.getMarksObtained());
                mark.setAbsent(item.absent());
                mark.setMarksObtained(item.absent() ? null : item.marksObtained());
                mark.setEnteredBy(actor);
            } else {
                mark = Mark.builder()
                        .enrollment(enrollment)
                        .component(comp)
                        .absent(item.absent())
                        .marksObtained(item.absent() ? null : item.marksObtained())
                        .enteredBy(actor)
                        .build();
            }
            mark = markRepository.save(mark);
            String newVal = mark.isAbsent() ? "ABSENT" : String.valueOf(mark.getMarksObtained());
            auditService.log(userId, "SAVE_MARK", "MARK", mark.getId(),
                    Map.of("enrollmentId", enrollment.getId(), "component", comp.getName(), "old", oldVal, "new", newVal,
                            "reason", req.reason() == null ? "" : req.reason()));
        }
    }

    /**
     * CSV format: rollNumber,componentName,marksOrABSENT
     */
    @Transactional
    public AcademicDtos.CsvImportResult importMarksCsv(Long offeringId, MultipartFile file, Long userId, Role role) {
        CourseOffering offering = getOfferingAndCheckAccess(offeringId, userId, role);
        if (offering.getSemester().getStatus() != SemesterStatus.OPEN && role != Role.ADMIN) {
            throw new ForbiddenException("Cannot import marks when semester is not OPEN");
        }
        List<AssessmentComponent> components = componentRepository.findByOfferingIdOrderByIdAsc(offeringId);
        Map<String, AssessmentComponent> compByName = new HashMap<>();
        components.forEach(c -> compByName.put(c.getName().toLowerCase(), c));
        List<Enrollment> enrollments = enrollmentRepository.findEnrolledByOfferingId(offeringId);
        Map<String, Enrollment> enrollByRoll = new HashMap<>();
        enrollments.forEach(e -> enrollByRoll.put(e.getStudent().getRollNumber().toUpperCase(), e));

        List<MarksDtos.MarkEntryItem> validEntries = new ArrayList<>();
        List<AcademicDtos.CsvImportResult.RowError> errors = new ArrayList<>();

        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String[] row;
            int rowNum = 0;
            while ((row = reader.readNext()) != null) {
                rowNum++;
                if (rowNum == 1 && row.length > 0 && row[0].toLowerCase().contains("roll")) continue;
                if (row.length < 3) {
                    errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, "Expected 3 columns: rollNumber,componentName,marks"));
                    continue;
                }
                String roll = row[0].trim().toUpperCase();
                String compName = row[1].trim().toLowerCase();
                String val = row[2].trim();
                Enrollment en = enrollByRoll.get(roll);
                AssessmentComponent comp = compByName.get(compName);
                if (en == null) { errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, "Student not enrolled: " + roll)); continue; }
                if (comp == null) { errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, "Unknown component: " + row[1])); continue; }
                if ("ABSENT".equalsIgnoreCase(val)) {
                    validEntries.add(new MarksDtos.MarkEntryItem(en.getId(), comp.getId(), null, true, null));
                } else {
                    try {
                        BigDecimal m = new BigDecimal(val);
                        if (m.compareTo(BigDecimal.ZERO) < 0 || m.compareTo(comp.getMaxMarks()) > 0) {
                            errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, "Marks out of range 0.." + comp.getMaxMarks()));
                            continue;
                        }
                        validEntries.add(new MarksDtos.MarkEntryItem(en.getId(), comp.getId(), m, false, null));
                    } catch (NumberFormatException ex) {
                        errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, "Invalid number: " + val));
                    }
                }
            }
        } catch (Exception e) {
            throw new BadRequestException("Failed to read CSV: " + e.getMessage());
        }

        if (!validEntries.isEmpty()) {
            saveBulkMarks(offeringId, new MarksDtos.BulkMarksRequest(validEntries, "CSV Import"), userId, role);
        }
        return new AcademicDtos.CsvImportResult(validEntries.size(), errors);
    }

    @Transactional(readOnly = true)
    public MarksDtos.CourseStatsDto getCourseStats(Long offeringId, Long userId, Role role) {
        getOfferingAndCheckAccess(offeringId, userId, role);
        List<AssessmentComponent> comps = componentRepository.findByOfferingIdOrderByIdAsc(offeringId);
        List<Enrollment> enrollments = enrollmentRepository.findEnrolledByOfferingId(offeringId);
        List<Mark> allMarks = markRepository.findByOfferingId(offeringId);

        Map<Long, Map<Long, Mark>> byEnrollment = new HashMap<>();
        allMarks.forEach(m -> byEnrollment.computeIfAbsent(m.getEnrollment().getId(), k -> new HashMap<>()).put(m.getComponent().getId(), m));

        var schemes = settingsService.getGradeScheme();
        var minOverall = settingsService.getDecimal("pass.min_overall_percent", "40");
        var minFinal = settingsService.getDecimal("pass.min_final_exam_percent", "35");
        var minAtt = settingsService.getDecimal("attendance.min_percent", "75");

        List<BigDecimal> percents = new ArrayList<>();
        int passed = 0;
        Map<String, Long> dist = new LinkedHashMap<>();

        for (Enrollment e : enrollments) {
            var eval = gradingEngine.evaluateCourse(comps, byEnrollment.getOrDefault(e.getId(), Map.of()),
                    null, false, minAtt, minOverall, minFinal, schemes);
            if (eval.status() != ResultStatus.INCOMPLETE) {
                percents.add(eval.totalPercent());
                if (eval.status() == ResultStatus.PASS) passed++;
                dist.merge(eval.letterGrade(), 1L, Long::sum);
            }
        }

        if (percents.isEmpty()) {
            return new MarksDtos.CourseStatsDto(offeringId, enrollments.size(), 0,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, dist);
        }

        BigDecimal sum = percents.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avg = sum.divide(BigDecimal.valueOf(percents.size()), 2, RoundingMode.HALF_UP);
        BigDecimal max = percents.stream().max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        BigDecimal min = percents.stream().min(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        BigDecimal passPct = BigDecimal.valueOf(passed * 100.0).divide(BigDecimal.valueOf(percents.size()), 2, RoundingMode.HALF_UP);

        return new MarksDtos.CourseStatsDto(offeringId, enrollments.size(), percents.size(), avg, max, min, passPct, dist);
    }

    @Transactional(readOnly = true)
    public List<MarksDtos.StudentCourseMarksDto> getStudentMarks(Long studentId, Long semesterId, Long userId, Role role) {
        Student student = studentRepository.findByIdAndDeletedAtIsNull(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (role == Role.STUDENT && !student.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Students can only view their own marks");
        }
        List<Enrollment> enrollments = enrollmentRepository.findEnrolledByStudentIdAndSemesterId(studentId, semesterId);
        if (role == Role.STUDENT && !enrollments.isEmpty()
                && enrollments.get(0).getOffering().getSemester().getStatus() != SemesterStatus.PUBLISHED) {
            throw new ForbiddenException("Marks are visible to students only after results are PUBLISHED");
        }
        List<Mark> marks = markRepository.findByStudentIdAndSemesterId(studentId, semesterId);
        Map<Long, List<Mark>> byEnrollment = new HashMap<>();
        marks.forEach(m -> byEnrollment.computeIfAbsent(m.getEnrollment().getId(), k -> new ArrayList<>()).add(m));

        return enrollments.stream().map(e -> new MarksDtos.StudentCourseMarksDto(
                e.getOffering().getId(),
                e.getOffering().getCourse().getCode(),
                e.getOffering().getCourse().getTitle(),
                e.getOffering().getCourse().getCredits(),
                byEnrollment.getOrDefault(e.getId(), List.of()).stream()
                        .map(m -> new MarksDtos.StudentComponentMarkDto(
                                m.getComponent().getName(), m.getComponent().getMaxMarks(), m.getComponent().getWeightage(),
                                m.getMarksObtained(), m.isAbsent()))
                        .toList()
        )).toList();
    }

    public CourseOffering getOfferingAndCheckAccess(Long offeringId, Long userId, Role role) {
        CourseOffering offering = offeringRepository.findById(offeringId)
                .orElseThrow(() -> new ResourceNotFoundException("Course offering not found: " + offeringId));
        if (role == Role.TEACHER) {
            Teacher teacher = teacherRepository.findByUserIdAndDeletedAtIsNull(userId)
                    .orElseThrow(() -> new ForbiddenException("Teacher profile not found"));
            if (!offering.getTeacher().getId().equals(teacher.getId())) {
                throw new ForbiddenException("You are not assigned to this course offering");
            }
        }
        return offering;
    }
}
