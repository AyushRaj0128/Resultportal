package com.example.resultportal.academic;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class AcademicDtos {
    public record DepartmentDto(Long id, String code, String name) {
        public static DepartmentDto from(Department d) { return new DepartmentDto(d.getId(), d.getCode(), d.getName()); }
    }
    public record DepartmentRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 120) String name) {}

    public record ProgramDto(Long id, Long departmentId, String departmentCode, String code, String name, int totalSemesters) {
        public static ProgramDto from(Program p) {
            return new ProgramDto(p.getId(), p.getDepartment().getId(), p.getDepartment().getCode(), p.getCode(), p.getName(), p.getTotalSemesters());
        }
    }
    public record ProgramRequest(@NotNull Long departmentId, @NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 120) String name, @Min(1) @Max(12) int totalSemesters) {}

    public record SemesterDto(Long id, String academicYear, int termNumber, LocalDate startDate, LocalDate endDate, SemesterStatus status) {
        public static SemesterDto from(Semester s) {
            return new SemesterDto(s.getId(), s.getAcademicYear(), s.getTermNumber(), s.getStartDate(), s.getEndDate(), s.getStatus());
        }
    }
    public record SemesterRequest(@NotBlank @Size(max = 9) String academicYear, @Min(1) @Max(12) int termNumber, @NotNull LocalDate startDate, @NotNull LocalDate endDate) {}
    public record SemesterStatusRequest(@NotNull SemesterStatus status, String reason) {}

    public record CourseDto(Long id, Long departmentId, String departmentCode, String code, String title, BigDecimal credits) {
        public static CourseDto from(Course c) {
            return new CourseDto(c.getId(), c.getDepartment().getId(), c.getDepartment().getCode(), c.getCode(), c.getTitle(), c.getCredits());
        }
    }
    public record CourseRequest(@NotNull Long departmentId, @NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 150) String title, @NotNull @DecimalMin("0.5") BigDecimal credits) {}

    public record OfferingDto(
            Long id, Long courseId, String courseCode, String courseTitle, BigDecimal credits,
            Long semesterId, String academicYear, int termNumber, SemesterStatus semesterStatus,
            Long teacherId, String teacherName, Long programId, String programCode, String section
    ) {
        public static OfferingDto from(CourseOffering o) {
            return new OfferingDto(
                    o.getId(), o.getCourse().getId(), o.getCourse().getCode(), o.getCourse().getTitle(), o.getCourse().getCredits(),
                    o.getSemester().getId(), o.getSemester().getAcademicYear(), o.getSemester().getTermNumber(), o.getSemester().getStatus(),
                    o.getTeacher().getId(), o.getTeacher().getFirstName() + " " + o.getTeacher().getLastName(),
                    o.getProgram().getId(), o.getProgram().getCode(), o.getSection()
            );
        }
    }
    public record OfferingRequest(@NotNull Long courseId, @NotNull Long semesterId, @NotNull Long teacherId, @NotNull Long programId, @NotBlank @Size(max = 10) String section) {}

    public record EnrollRequest(@NotEmpty List<Long> studentIds) {}
    public record EnrollmentDto(Long id, Long studentId, String rollNumber, String studentName, EnrollmentStatus status) {
        public static EnrollmentDto from(Enrollment e) {
            return new EnrollmentDto(e.getId(), e.getStudent().getId(), e.getStudent().getRollNumber(),
                    e.getStudent().getFirstName() + " " + e.getStudent().getLastName(), e.getStatus());
        }
    }
    public record CsvImportResult(int importedCount, List<RowError> errors) {
        public record RowError(int rowNumber, String message) {}
    }
}
