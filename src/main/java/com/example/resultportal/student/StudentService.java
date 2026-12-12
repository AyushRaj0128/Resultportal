package com.example.resultportal.student;

import com.example.resultportal.academic.*;
import com.example.resultportal.audit.AuditService;
import com.example.resultportal.common.*;
import com.example.resultportal.config.AppProperties;
import com.example.resultportal.teacher.Teacher;
import com.example.resultportal.teacher.TeacherRepository;
import com.example.resultportal.user.*;
import com.opencsv.CSVReader;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final ProgramRepository programRepository;
    private final TeacherRepository teacherRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public PageResponse<StudentDtos.StudentDto> search(
            String q, Long programId, Integer semester, StudentStatus status,
            Long currentUserId, Role role, Pageable pageable
    ) {
        String query = (q != null && !q.isBlank()) ? q.trim() : null;
        if (role == Role.TEACHER) {
            Teacher teacher = teacherRepository.findByUserIdAndDeletedAtIsNull(currentUserId)
                    .orElseThrow(() -> new ResourceNotFoundException("Teacher profile not found"));
            Page<Student> page = studentRepository.searchForTeacher(teacher.getId(), query, pageable);
            return PageResponse.from(page.map(StudentDtos.StudentDto::from));
        }
        Page<Student> page = studentRepository.search(query, programId, semester, status, pageable);
        return PageResponse.from(page.map(StudentDtos.StudentDto::from));
    }

    @Transactional(readOnly = true)
    public StudentDtos.StudentDto getById(Long id, Long currentUserId, Role role) {
        Student s = studentRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + id));
        if (role == Role.STUDENT && !s.getUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("Students can only access their own profile");
        }
        return StudentDtos.StudentDto.from(s);
    }

    @Transactional(readOnly = true)
    public StudentDtos.StudentDto getMyProfile(Long userId) {
        Student s = studentRepository.findByUserIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        return StudentDtos.StudentDto.from(s);
    }

    @Transactional
    public StudentDtos.StudentDto create(StudentDtos.CreateStudentRequest req, Long actorUserId) {
        validateAgeAtAdmission(req.dateOfBirth(), req.admissionYear());
        String email = req.email().trim().toLowerCase();
        String roll = req.rollNumber().trim().toUpperCase();
        if (userRepository.existsByEmail(email)) throw new ConflictException("Email already exists: " + email);
        if (studentRepository.existsByRollNumber(roll)) throw new ConflictException("Roll number already exists: " + roll);

        Program program = programRepository.findById(req.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Program not found"));

        User user = userRepository.save(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(appProperties.getStudent().getDefaultPassword()))
                .role(Role.STUDENT)
                .active(true)
                .mustChangePassword(appProperties.getStudent().isForcePasswordChange())
                .build());

        Student student = studentRepository.save(Student.builder()
                .user(user)
                .program(program)
                .rollNumber(roll)
                .firstName(req.firstName().trim())
                .lastName(req.lastName().trim())
                .dateOfBirth(req.dateOfBirth())
                .gender(req.gender())
                .phone(blankToNull(req.phone()))
                .address(blankToNull(req.address()))
                .guardianName(blankToNull(req.guardianName()))
                .guardianPhone(blankToNull(req.guardianPhone()))
                .admissionYear(req.admissionYear())
                .currentSemester(req.currentSemester())
                .status(StudentStatus.ACTIVE)
                .build());

        auditService.log(actorUserId, "CREATE_STUDENT", "STUDENT", student.getId(), Map.of("rollNumber", roll));
        return StudentDtos.StudentDto.from(student);
    }

    @Transactional
    public StudentDtos.StudentDto update(Long id, StudentDtos.UpdateStudentRequest req, Long actorUserId) {
        Student s = studentRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + id));
        validateAgeAtAdmission(req.dateOfBirth(), s.getAdmissionYear());
        Program program = programRepository.findById(req.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Program not found"));

        s.setProgram(program);
        s.setFirstName(req.firstName().trim());
        s.setLastName(req.lastName().trim());
        s.setDateOfBirth(req.dateOfBirth());
        s.setGender(req.gender());
        s.setPhone(blankToNull(req.phone()));
        s.setAddress(blankToNull(req.address()));
        s.setGuardianName(blankToNull(req.guardianName()));
        s.setGuardianPhone(blankToNull(req.guardianPhone()));
        s.setCurrentSemester(req.currentSemester());
        s.setStatus(req.status());

        s = studentRepository.save(s);
        auditService.log(actorUserId, "UPDATE_STUDENT", "STUDENT", s.getId(), Map.of("rollNumber", s.getRollNumber()));
        return StudentDtos.StudentDto.from(s);
    }

    @Transactional
    public void softDelete(Long id, Long actorUserId) {
        Student s = studentRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + id));
        LocalDateTime now = LocalDateTime.now();
        s.setDeletedAt(now);
        s.setStatus(StudentStatus.INACTIVE);
        s.getUser().setActive(false);
        s.getUser().setDeletedAt(now);
        studentRepository.save(s);
        auditService.log(actorUserId, "DELETE_STUDENT", "STUDENT", id, Map.of("rollNumber", s.getRollNumber()));
    }

    /**
     * Expected CSV columns: rollNumber,email,firstName,lastName,dateOfBirth(YYYY-MM-DD),gender,programCode,admissionYear,currentSemester
     */
    @Transactional
    public AcademicDtos.CsvImportResult importCsv(MultipartFile file, Long actorUserId) {
        int imported = 0;
        List<AcademicDtos.CsvImportResult.RowError> errors = new ArrayList<>();
        Map<String, Program> programByCode = new HashMap<>();
        programRepository.findAll().forEach(p -> programByCode.put(p.getCode().toUpperCase(), p));

        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String[] row;
            int rowNum = 0;
            while ((row = reader.readNext()) != null) {
                rowNum++;
                if (rowNum == 1 && row.length > 0 && row[0].toLowerCase().contains("roll")) continue;
                if (row.length < 9) {
                    errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, "Expected 9 columns: rollNumber,email,firstName,lastName,dob,gender,programCode,admissionYear,currentSemester"));
                    continue;
                }
                try {
                    String roll = row[0].trim().toUpperCase();
                    String email = row[1].trim().toLowerCase();
                    String firstName = row[2].trim();
                    String lastName = row[3].trim();
                    LocalDate dob = LocalDate.parse(row[4].trim());
                    Gender gender = Gender.valueOf(row[5].trim().toUpperCase());
                    String progCode = row[6].trim().toUpperCase();
                    int admYear = Integer.parseInt(row[7].trim());
                    int curSem = Integer.parseInt(row[8].trim());

                    if (!email.contains("@")) throw new IllegalArgumentException("Invalid email");
                    Program prog = programByCode.get(progCode);
                    if (prog == null) throw new IllegalArgumentException("Unknown program code: " + progCode);
                    validateAgeAtAdmission(dob, admYear);
                    if (userRepository.existsByEmail(email)) throw new IllegalArgumentException("Email already exists");
                    if (studentRepository.existsByRollNumber(roll)) throw new IllegalArgumentException("Roll number already exists");

                    User u = userRepository.save(User.builder()
                            .email(email)
                            .passwordHash(passwordEncoder.encode(appProperties.getStudent().getDefaultPassword()))
                            .role(Role.STUDENT)
                            .active(true)
                            .mustChangePassword(appProperties.getStudent().isForcePasswordChange())
                            .build());
                    studentRepository.save(Student.builder()
                            .user(u).program(prog).rollNumber(roll)
                            .firstName(firstName).lastName(lastName)
                            .dateOfBirth(dob).gender(gender)
                            .admissionYear(admYear).currentSemester(curSem)
                            .status(StudentStatus.ACTIVE).build());
                    imported++;
                } catch (Exception ex) {
                    errors.add(new AcademicDtos.CsvImportResult.RowError(rowNum, ex.getMessage()));
                }
            }
        } catch (Exception e) {
            throw new BadRequestException("Failed to read CSV file: " + e.getMessage());
        }
        auditService.log(actorUserId, "IMPORT_STUDENTS_CSV", "STUDENT", null, Map.of("imported", imported, "errors", errors.size()));
        return new AcademicDtos.CsvImportResult(imported, errors);
    }

    private void validateAgeAtAdmission(LocalDate dob, int admissionYear) {
        int age = admissionYear - dob.getYear();
        if (age < 15 || age > 60) {
            throw new BadRequestException("Student age at admission must be between 15 and 60");
        }
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
