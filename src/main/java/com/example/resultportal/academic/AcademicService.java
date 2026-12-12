package com.example.resultportal.academic;

import com.example.resultportal.audit.AuditService;
import com.example.resultportal.common.*;
import com.example.resultportal.student.Student;
import com.example.resultportal.student.StudentRepository;
import com.example.resultportal.teacher.Teacher;
import com.example.resultportal.teacher.TeacherRepository;
import com.opencsv.CSVReader;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AcademicService {

    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final SemesterRepository semesterRepository;
    private final CourseRepository courseRepository;
    private final CourseOfferingRepository offeringRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final AuditService auditService;

    // Departments
    @Transactional(readOnly = true)
    public List<AcademicDtos.DepartmentDto> listDepartments() {
        return departmentRepository.findAll().stream().map(AcademicDtos.DepartmentDto::from).toList();
    }

    @Transactional
    public AcademicDtos.DepartmentDto createDepartment(AcademicDtos.DepartmentRequest req) {
        String code = req.code().trim().toUpperCase();
        if (departmentRepository.existsByCode(code)) throw new ConflictException("Department code exists: " + code);
        Department d = departmentRepository.save(Department.builder().code(code).name(req.name().trim()).build());
        return AcademicDtos.DepartmentDto.from(d);
    }

    @Transactional
    public AcademicDtos.DepartmentDto updateDepartment(Long id, AcademicDtos.DepartmentRequest req) {
        Department d = departmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        d.setCode(req.code().trim().toUpperCase());
        d.setName(req.name().trim());
        return AcademicDtos.DepartmentDto.from(departmentRepository.save(d));
    }

    // Programs
    @Transactional(readOnly = true)
    public List<AcademicDtos.ProgramDto> listPrograms() {
        return programRepository.findAll().stream().map(AcademicDtos.ProgramDto::from).toList();
    }

    @Transactional
    public AcademicDtos.ProgramDto createProgram(AcademicDtos.ProgramRequest req) {
        String code = req.code().trim().toUpperCase();
        if (programRepository.existsByCode(code)) throw new ConflictException("Program code exists: " + code);
        Department dept = departmentRepository.findById(req.departmentId()).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        Program p = programRepository.save(Program.builder().department(dept).code(code).name(req.name().trim()).totalSemesters(req.totalSemesters()).build());
        return AcademicDtos.ProgramDto.from(p);
    }

    @Transactional
    public AcademicDtos.ProgramDto updateProgram(Long id, AcademicDtos.ProgramRequest req) {
        Program p = programRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Program not found"));
        Department dept = departmentRepository.findById(req.departmentId()).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        p.setDepartment(dept);
        p.setCode(req.code().trim().toUpperCase());
        p.setName(req.name().trim());
        p.setTotalSemesters(req.totalSemesters());
        return AcademicDtos.ProgramDto.from(programRepository.save(p));
    }

    // Semesters
    @Transactional(readOnly = true)
    public List<AcademicDtos.SemesterDto> listSemesters() {
        return semesterRepository.findAll().stream().map(AcademicDtos.SemesterDto::from).toList();
    }

    @Transactional
    public AcademicDtos.SemesterDto createSemester(AcademicDtos.SemesterRequest req) {
        if (!req.endDate().isAfter(req.startDate())) throw new BadRequestException("End date must be after start date");
        if (semesterRepository.existsByAcademicYearAndTermNumber(req.academicYear().trim(), req.termNumber())) {
            throw new ConflictException("Semester already exists for academic year and term");
        }
        Semester s = semesterRepository.save(Semester.builder()
                .academicYear(req.academicYear().trim())
                .termNumber(req.termNumber())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .status(SemesterStatus.OPEN)
                .build());
        return AcademicDtos.SemesterDto.from(s);
    }

    @Transactional
    public AcademicDtos.SemesterDto updateSemesterStatus(Long id, AcademicDtos.SemesterStatusRequest req, Long actorUserId) {
        Semester s = semesterRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Semester not found"));
        SemesterStatus old = s.getStatus();
        SemesterStatus next = req.status();
        boolean movingBackward = (old == SemesterStatus.PUBLISHED && next != SemesterStatus.PUBLISHED)
                || (old == SemesterStatus.LOCKED && next == SemesterStatus.OPEN);
        if (movingBackward && (req.reason() == null || req.reason().isBlank())) {
            throw new BadRequestException("Reason is mandatory when moving semester status backward");
        }
        s.setStatus(next);
        s = semesterRepository.save(s);
        auditService.log(actorUserId, "SEMESTER_STATUS_CHANGE", "SEMESTER", id,
                Map.of("from", old.name(), "to", next.name(), "reason", req.reason() == null ? "" : req.reason()));
        return AcademicDtos.SemesterDto.from(s);
    }

    // Courses
    @Transactional(readOnly = true)
    public PageResponse<AcademicDtos.CourseDto> listCourses(Pageable pageable) {
        Page<Course> page = courseRepository.findAllByDeletedAtIsNull(pageable);
        return PageResponse.from(page.map(AcademicDtos.CourseDto::from));
    }

    @Transactional
    public AcademicDtos.CourseDto createCourse(AcademicDtos.CourseRequest req) {
        String code = req.code().trim().toUpperCase();
        if (courseRepository.existsByCode(code)) throw new ConflictException("Course code exists: " + code);
        Department dept = departmentRepository.findById(req.departmentId()).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        Course c = courseRepository.save(Course.builder().department(dept).code(code).title(req.title().trim()).credits(req.credits()).build());
        return AcademicDtos.CourseDto.from(c);
    }

    @Transactional
    public AcademicDtos.CourseDto updateCourse(Long id, AcademicDtos.CourseRequest req) {
        Course c = courseRepository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        Department dept = departmentRepository.findById(req.departmentId()).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        c.setDepartment(dept);
        c.setCode(req.code().trim().toUpperCase());
        c.setTitle(req.title().trim());
        c.setCredits(req.credits());
        return AcademicDtos.CourseDto.from(courseRepository.save(c));
    }

    @Transactional
    public void deleteCourse(Long id) {
        Course c = courseRepository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        c.setDeletedAt(LocalDateTime.now());
        courseRepository.save(c);
    }

    // Offerings
    @Transactional(readOnly = true)
    public List<AcademicDtos.OfferingDto> listOfferings() {
        return offeringRepository.findAllDetailed().stream().map(AcademicDtos.OfferingDto::from).toList();
    }

    @Transactional
    public AcademicDtos.OfferingDto createOffering(AcademicDtos.OfferingRequest req) {
        String sec = req.section().trim().toUpperCase();
        if (offeringRepository.existsByCourseIdAndSemesterIdAndProgramIdAndSection(req.courseId(), req.semesterId(), req.programId(), sec)) {
            throw new ConflictException("Course offering already exists for this course, semester, program and section");
        }
        Course c = courseRepository.findByIdAndDeletedAtIsNull(req.courseId()).orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        Semester s = semesterRepository.findById(req.semesterId()).orElseThrow(() -> new ResourceNotFoundException("Semester not found"));
        Teacher t = teacherRepository.findByIdAndDeletedAtIsNull(req.teacherId()).orElseThrow(() -> new ResourceNotFoundException("Teacher not found"));
        Program p = programRepository.findById(req.programId()).orElseThrow(() -> new ResourceNotFoundException("Program not found"));
        CourseOffering o = offeringRepository.save(CourseOffering.builder().course(c).semester(s).teacher(t).program(p).section(sec).build());
        return AcademicDtos.OfferingDto.from(o);
    }

    // Enrollments
    @Transactional(readOnly = true)
    public List<AcademicDtos.EnrollmentDto> listEnrollments(Long offeringId) {
        return enrollmentRepository.findEnrolledByOfferingId(offeringId).stream().map(AcademicDtos.EnrollmentDto::from).toList();
    }

    @Transactional
    public List<AcademicDtos.EnrollmentDto> enrollStudents(Long offeringId, List<Long> studentIds) {
        CourseOffering offering = offeringRepository.findById(offeringId).orElseThrow(() -> new ResourceNotFoundException("Offering not found"));
        List<AcademicDtos.EnrollmentDto> result = new ArrayList<>();
        for (Long sid : studentIds) {
            if (enrollmentRepository.existsByStudentIdAndOfferingId(sid, offeringId)) {
                throw new ConflictException("Student " + sid + " is already enrolled in offering " + offeringId);
            }
            Student st = studentRepository.findByIdAndDeletedAtIsNull(sid).orElseThrow(() -> new ResourceNotFoundException("Student not found: " + sid));
            Enrollment e = enrollmentRepository.save(Enrollment.builder().student(st).offering(offering).status(EnrollmentStatus.ENROLLED).build());
            result.add(AcademicDtos.EnrollmentDto.from(e));
        }
        return result;
    }

    @Transactional
    public AcademicDtos.CsvImportResult importEnrollmentsCsv(Long offeringId, MultipartFile file) {
        CourseOffering offering = offeringRepository.findById(offeringId).orElseThrow(() -> new ResourceNotFoundException("Offering not found"));
        int imported = 0;
        List<AcademicDtos.CsvImportResult.RowError> errors = new ArrayList<>();
        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String[] row;
            int rowNum = 0;
            while ((row = reader.readNext()) != null) {
                rowNum++;
                if (rowNum == 1 && row.length > 0 && row[0].toLowerCase().contains("roll")) continue;
                if (row.length == 0 || row[0].isBlank()) {
                    errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, "Missing rollNumber"));
                    continue;
                }
                String roll = row[0].trim();
                Optional<Student> stOpt = studentRepository.findByRollNumberAndDeletedAtIsNull(roll);
                if (stOpt.isEmpty()) {
                    errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, "Student not found: " + roll));
                    continue;
                }
                Student st = stOpt.get();
                if (enrollmentRepository.existsByStudentIdAndOfferingId(st.getId(), offeringId)) {
                    errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, "Already enrolled: " + roll));
                    continue;
                }
                enrollmentRepository.save(Enrollment.builder().student(st).offering(offering).status(EnrollmentStatus.ENROLLED).build());
                imported++;
            }
        } catch (Exception e) {
            throw new BadRequestException("Failed to parse CSV: " + e.getMessage());
        }
        return new AcademicDtos.CsvImportResult(imported, errors);
    }
}
