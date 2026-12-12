package com.example.resultportal.marks;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class MarksDtos {
    public record ComponentDto(Long id, Long offeringId, String name, BigDecimal maxMarks, BigDecimal weightage, boolean finalExam) {
        public static ComponentDto from(AssessmentComponent c) {
            return new ComponentDto(c.getId(), c.getOffering().getId(), c.getName(), c.getMaxMarks(), c.getWeightage(), c.isFinalExam());
        }
    }

    public record ComponentRequest(
            @NotBlank @Size(max = 60) String name,
            @NotNull @DecimalMin("1.00") BigDecimal maxMarks,
            @NotNull @DecimalMin("0.01") @DecimalMax("100.00") BigDecimal weightage,
            boolean finalExam
    ) {}

    public record MarkEntryItem(
            @NotNull Long enrollmentId,
            @NotNull Long componentId,
            BigDecimal marksObtained,
            boolean absent,
            Long version
    ) {}

    public record BulkMarksRequest(
            @NotEmpty @Valid List<MarkEntryItem> entries,
            String reason
    ) {}

    public record MarkCellDto(Long markId, Long componentId, BigDecimal marksObtained, boolean absent, Long version) {}

    public record StudentMarksRowDto(
            Long enrollmentId, Long studentId, String rollNumber, String studentName,
            Map<Long, MarkCellDto> marksByComponent
    ) {}

    public record OfferingMarksGridDto(
            Long offeringId, String courseCode, String courseTitle,
            List<ComponentDto> components,
            List<StudentMarksRowDto> rows
    ) {}

    public record CourseStatsDto(
            Long offeringId, int totalStudents, int evaluatedStudents,
            BigDecimal averagePercent, BigDecimal highestPercent, BigDecimal lowestPercent,
            BigDecimal passPercentage, Map<String, Long> gradeDistribution
    ) {}

    public record StudentCourseMarksDto(
            Long offeringId, String courseCode, String courseTitle, BigDecimal credits,
            List<StudentComponentMarkDto> components
    ) {}

    public record StudentComponentMarkDto(String componentName, BigDecimal maxMarks, BigDecimal weightage, BigDecimal marksObtained, boolean absent) {}
}
