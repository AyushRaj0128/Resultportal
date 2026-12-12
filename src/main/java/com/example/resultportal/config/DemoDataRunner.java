package com.example.resultportal.config;

import com.example.resultportal.academic.*;
import com.example.resultportal.attendance.*;
import com.example.resultportal.marks.*;
import com.example.resultportal.student.*;
import com.example.resultportal.teacher.*;
import com.example.resultportal.user.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Slf4j
@Component
@Profile("demo")
@Order(2)
@RequiredArgsConstructor
public class DemoDataRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final SemesterRepository semesterRepository;
    private final CourseRepository courseRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final CourseOfferingRepository offeringRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssessmentComponentRepository componentRepository;
    private final MarkRepository markRepository;
    private final AttendanceSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (departmentRepository.count() > 0) {
            return;
        }
        log.info("Seeding demo data...");

        Department cse = departmentRepository.save(Department.builder()
                .code("CSE").name("Computer Science & Engineering").build());

        Program btech = programRepository.save(Program.builder()
                .department(cse).code("BTECH-CSE").name("B.Tech Computer Science").totalSemesters(8).build());

        Semester sem = semesterRepository.save(Semester.builder()
                .academicYear("2026-2027").termNumber(3)
                .startDate(LocalDate.now().minusMonths(2))
                .endDate(LocalDate.now().plusMonths(3))
                .status(SemesterStatus.OPEN).build());

        String teacherHash = passwordEncoder.encode("Teacher@123");
        List<Teacher> teachers = new ArrayList<>();
        String[][] tData = {
                {"teacher1@demo.edu", "EMP001", "Aarav", "Sharma", "Associate Professor"},
                {"teacher2@demo.edu", "EMP002", "Priya", "Nair", "Assistant Professor"},
                {"teacher3@demo.edu", "EMP003", "Rohan", "Verma", "Professor"}
        };
        for (String[] td : tData) {
            User u = userRepository.save(User.builder()
                    .email(td[0]).passwordHash(teacherHash).role(Role.TEACHER).active(true).build());
            teachers.add(teacherRepository.save(Teacher.builder()
                    .user(u).department(cse).employeeId(td[1]).firstName(td[2]).lastName(td[3])
                    .phone("+919876543210").designation(td[4]).build()));
        }

        String[][] cData = {
                {"CS301", "Data Structures & Algorithms", "4.0"},
                {"CS302", "Database Management Systems", "4.0"},
                {"CS303", "Operating Systems", "4.0"},
                {"CS304", "Computer Networks", "3.0"},
                {"CS305", "Software Engineering", "3.0"}
        };
        List<CourseOffering> offerings = new ArrayList<>();
        for (int i = 0; i < cData.length; i++) {
            Course c = courseRepository.save(Course.builder()
                    .department(cse).code(cData[i][0]).title(cData[i][1]).credits(new BigDecimal(cData[i][2])).build());
            CourseOffering o = offeringRepository.save(CourseOffering.builder()
                    .course(c).semester(sem).teacher(teachers.get(i % teachers.size())).program(btech).section("A").build());
            offerings.add(o);

            componentRepository.save(AssessmentComponent.builder().offering(o).name("Internal 1").maxMarks(new BigDecimal("20")).weightage(new BigDecimal("20")).finalExam(false).build());
            componentRepository.save(AssessmentComponent.builder().offering(o).name("Internal 2").maxMarks(new BigDecimal("20")).weightage(new BigDecimal("20")).finalExam(false).build());
            componentRepository.save(AssessmentComponent.builder().offering(o).name("Assignment").maxMarks(new BigDecimal("10")).weightage(new BigDecimal("10")).finalExam(false).build());
            componentRepository.save(AssessmentComponent.builder().offering(o).name("End Semester Exam").maxMarks(new BigDecimal("50")).weightage(new BigDecimal("50")).finalExam(true).build());
        }

        String studentHash = passwordEncoder.encode("Student@123");
        List<Student> students = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            String email = "student" + i + "@demo.edu";
            User u = userRepository.save(User.builder()
                    .email(email).passwordHash(studentHash).role(Role.STUDENT).active(true).mustChangePassword(false).build());
            Student s = studentRepository.save(Student.builder()
                    .user(u).program(btech).rollNumber(String.format("CSE2026%03d", i))
                    .firstName("Student").lastName("Demo" + i)
                    .dateOfBirth(LocalDate.of(2005, (i % 12) + 1, (i % 27) + 1))
                    .gender(i % 2 == 0 ? Gender.FEMALE : Gender.MALE)
                    .phone("+919800000" + String.format("%03d", i))
                    .admissionYear(2025).currentSemester(3).status(StudentStatus.ACTIVE).build());
            students.add(s);
        }

        Random rng = new Random(42);
        User adminUser = userRepository.findByEmailAndDeletedAtIsNull("admin@demo.edu").orElse(teachers.get(0).getUser());

        for (CourseOffering o : offerings) {
            List<AssessmentComponent> comps = componentRepository.findByOfferingIdOrderByIdAsc(o.getId());
            List<Enrollment> enrollments = new ArrayList<>();
            for (Student s : students) {
                enrollments.add(enrollmentRepository.save(Enrollment.builder().student(s).offering(o).status(EnrollmentStatus.ENROLLED).build()));
            }

            // Sample marks for first 20 students
            for (int i = 0; i < 20; i++) {
                Enrollment en = enrollments.get(i);
                for (AssessmentComponent comp : comps) {
                    int max = comp.getMaxMarks().intValue();
                    int val = Math.max(0, Math.min(max, (int) (max * (0.45 + rng.nextDouble() * 0.52))));
                    markRepository.save(Mark.builder()
                            .enrollment(en).component(comp)
                            .marksObtained(new BigDecimal(val)).absent(false).enteredBy(adminUser).build());
                }
            }

            // 10 attendance sessions per course
            for (int d = 1; d <= 10; d++) {
                AttendanceSession session = sessionRepository.save(AttendanceSession.builder()
                        .offering(o).sessionDate(LocalDate.now().minusDays(15 - d)).sessionNo(1)
                        .topic("Lecture " + d).takenBy(o.getTeacher().getUser()).build());
                for (Enrollment en : enrollments) {
                    AttendanceStatus st = rng.nextInt(10) < 8 ? AttendanceStatus.PRESENT
                            : (rng.nextInt(2) == 0 ? AttendanceStatus.LATE : AttendanceStatus.ABSENT);
                    recordRepository.save(AttendanceRecord.builder().session(session).enrollment(en).status(st).build());
                }
            }
        }
        log.info("Demo data seeded: 3 teachers, 5 courses, 30 students.");
    }
}
