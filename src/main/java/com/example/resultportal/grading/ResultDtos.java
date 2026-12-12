package com.example.resultportal.grading;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ResultDtos {
    public record ProcessSummaryDto(
            Long semesterId, int totalStudentsProcessed, int passedCount, int failedCount,
            int detainedCount, int incompleteCount, List<IncompleteStudentDto> incompleteStudents
    ) {}

    public record IncompleteStudentDto(Long studentId, String rollNumber, String studentName, List<String> incompleteCourses) {}

    public record CourseResultDto(
            Long offeringId, String courseCode, String courseTitle, BigDecimal credits,
            BigDecimal totalPercent, String letterGrade, BigDecimal gradePoints,
            BigDecimal attendancePercent, ResultStatus status
    ) {}

    public record SemesterResultDto(
            Long id, Long studentId, String rollNumber, String studentName, String programCode,
            Long semesterId, String academicYear, int termNumber, String semesterStatus,
            BigDecimal totalCredits, BigDecimal earnedCredits, BigDecimal sgpa, BigDecimal cgpa,
            ResultStatus status, Integer rankInProgram, LocalDateTime processedAt,
            List<CourseResultDto> courses
    ) {}

    public record RevaluateRequest(
            BigDecimal marksObtained,
            boolean absent,
            @NotBlank String reason
    ) {}

    public record TopperDto(int rank, Long studentId, String rollNumber, String studentName, BigDecimal sgpa, BigDecimal cgpa) {}
}
