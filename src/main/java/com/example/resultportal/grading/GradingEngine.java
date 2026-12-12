package com.example.resultportal.grading;

import com.example.resultportal.marks.AssessmentComponent;
import com.example.resultportal.marks.Mark;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Component
public class GradingEngine {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public record CourseEvaluation(
            BigDecimal totalPercent,
            String letterGrade,
            BigDecimal gradePoints,
            ResultStatus status
    ) {}

    public record CourseCreditPoint(BigDecimal credits, BigDecimal gradePoints, ResultStatus status) {}

    public CourseEvaluation evaluateCourse(
            List<AssessmentComponent> components,
            Map<Long, Mark> marksByComponentId,
            BigDecimal attendancePercent,
            boolean detainOnShortage,
            BigDecimal minAttendancePercent,
            BigDecimal minOverallPercent,
            BigDecimal minFinalExamPercent,
            List<GradeScheme> schemes
    ) {
        if (components == null || components.isEmpty()) {
            return new CourseEvaluation(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), "I", BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP), ResultStatus.INCOMPLETE);
        }

        BigDecimal totalPercent = BigDecimal.ZERO;
        boolean finalExamFailed = false;

        for (AssessmentComponent comp : components) {
            Mark m = marksByComponentId.get(comp.getId());
            if (m == null || (!m.isAbsent() && m.getMarksObtained() == null)) {
                return new CourseEvaluation(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), "I", BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP), ResultStatus.INCOMPLETE);
            }
            BigDecimal obtained = m.isAbsent() ? BigDecimal.ZERO : m.getMarksObtained();
            BigDecimal compPercent = obtained
                    .multiply(HUNDRED)
                    .divide(comp.getMaxMarks(), 6, RoundingMode.HALF_UP);

            if (comp.isFinalExam() && minFinalExamPercent.compareTo(BigDecimal.ZERO) > 0) {
                if (compPercent.compareTo(minFinalExamPercent) < 0) {
                    finalExamFailed = true;
                }
            }

            BigDecimal weighted = compPercent
                    .multiply(comp.getWeightage())
                    .divide(HUNDRED, 6, RoundingMode.HALF_UP);
            totalPercent = totalPercent.add(weighted);
        }

        totalPercent = totalPercent.setScale(2, RoundingMode.HALF_UP);

        if (detainOnShortage && attendancePercent != null && attendancePercent.compareTo(minAttendancePercent) < 0) {
            return new CourseEvaluation(totalPercent, "F", BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP), ResultStatus.DETAINED);
        }

        if (finalExamFailed || totalPercent.compareTo(minOverallPercent) < 0) {
            return new CourseEvaluation(totalPercent, "F", BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP), ResultStatus.FAIL);
        }

        GradeScheme matched = matchScheme(totalPercent, schemes);
        if (matched == null || !matched.isPass()) {
            return new CourseEvaluation(totalPercent, "F", BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP), ResultStatus.FAIL);
        }
        return new CourseEvaluation(totalPercent, matched.getLetter(), matched.getGradePoints(), ResultStatus.PASS);
    }

    public GradeScheme matchScheme(BigDecimal percent, List<GradeScheme> schemes) {
        for (GradeScheme gs : schemes) {
            if (percent.compareTo(gs.getMinPercent()) >= 0 && percent.compareTo(gs.getMaxPercent()) <= 0) {
                return gs;
            }
        }
        // Fallback for rounding edge cases like 89.999 if any
        return schemes.stream()
                .filter(gs -> percent.compareTo(gs.getMinPercent()) >= 0)
                .findFirst()
                .orElse(null);
    }

    public BigDecimal calculateGpa(List<CourseCreditPoint> items) {
        BigDecimal totalPoints = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;
        for (CourseCreditPoint item : items) {
            if (item.status() == ResultStatus.INCOMPLETE || item.status() == ResultStatus.WITHHELD) continue;
            totalPoints = totalPoints.add(item.gradePoints().multiply(item.credits()));
            totalCredits = totalCredits.add(item.credits());
        }
        if (totalCredits.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return totalPoints.divide(totalCredits, 2, RoundingMode.HALF_UP);
    }

    public ResultStatus determineSemesterStatus(List<ResultStatus> courseStatuses) {
        if (courseStatuses.isEmpty()) return ResultStatus.INCOMPLETE;
        if (courseStatuses.stream().anyMatch(s -> s == ResultStatus.FAIL)) return ResultStatus.FAIL;
        if (courseStatuses.stream().anyMatch(s -> s == ResultStatus.DETAINED)) return ResultStatus.DETAINED;
        if (courseStatuses.stream().anyMatch(s -> s == ResultStatus.INCOMPLETE)) return ResultStatus.INCOMPLETE;
        if (courseStatuses.stream().anyMatch(s -> s == ResultStatus.WITHHELD)) return ResultStatus.WITHHELD;
        return ResultStatus.PASS;
    }

    /**
     * Competition ranking (1, 2, 2, 4) for PASS students sorted by SGPA descending.
     */
    public List<Integer> computeCompetitionRanks(List<BigDecimal> sortedSgpasDesc) {
        List<Integer> ranks = new ArrayList<>(sortedSgpasDesc.size());
        for (int i = 0; i < sortedSgpasDesc.size(); i++) {
            if (i == 0 || sortedSgpasDesc.get(i).compareTo(sortedSgpasDesc.get(i - 1)) != 0) {
                ranks.add(i + 1);
            } else {
                ranks.add(ranks.get(i - 1));
            }
        }
        return ranks;
    }
}
