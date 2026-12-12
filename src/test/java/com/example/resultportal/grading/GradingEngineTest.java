package com.example.resultportal.grading;

import com.example.resultportal.attendance.*;
import com.example.resultportal.marks.AssessmentComponent;
import com.example.resultportal.marks.Mark;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GradingEngineTest {

    private GradingEngine engine;
    private List<GradeScheme> schemes;

    @BeforeEach
    void setUp() {
        engine = new GradingEngine();
        schemes = List.of(
                GradeScheme.builder().letter("O").minPercent(new BigDecimal("90.00")).maxPercent(new BigDecimal("100.00")).gradePoints(new BigDecimal("10.0")).pass(true).build(),
                GradeScheme.builder().letter("A+").minPercent(new BigDecimal("80.00")).maxPercent(new BigDecimal("89.99")).gradePoints(new BigDecimal("9.0")).pass(true).build(),
                GradeScheme.builder().letter("A").minPercent(new BigDecimal("70.00")).maxPercent(new BigDecimal("79.99")).gradePoints(new BigDecimal("8.0")).pass(true).build(),
                GradeScheme.builder().letter("B+").minPercent(new BigDecimal("60.00")).maxPercent(new BigDecimal("69.99")).gradePoints(new BigDecimal("7.0")).pass(true).build(),
                GradeScheme.builder().letter("B").minPercent(new BigDecimal("50.00")).maxPercent(new BigDecimal("59.99")).gradePoints(new BigDecimal("6.0")).pass(true).build(),
                GradeScheme.builder().letter("C").minPercent(new BigDecimal("40.00")).maxPercent(new BigDecimal("49.99")).gradePoints(new BigDecimal("5.0")).pass(true).build(),
                GradeScheme.builder().letter("F").minPercent(new BigDecimal("0.00")).maxPercent(new BigDecimal("39.99")).gradePoints(new BigDecimal("0.0")).pass(false).build()
        );
    }

    @Test
    void fr33_weightedPercentageWithMixedMaxima() {
        var c1 = AssessmentComponent.builder().id(1L).name("Int1").maxMarks(new BigDecimal("25")).weightage(new BigDecimal("20")).finalExam(false).build();
        var c2 = AssessmentComponent.builder().id(2L).name("Final").maxMarks(new BigDecimal("100")).weightage(new BigDecimal("80")).finalExam(true).build();
        var marks = Map.of(
                1L, Mark.builder().marksObtained(new BigDecimal("20")).absent(false).build(),
                2L, Mark.builder().marksObtained(new BigDecimal("75")).absent(false).build()
        );
        var res = engine.evaluateCourse(List.of(c1, c2), marks, new BigDecimal("90"), false,
                new BigDecimal("75"), new BigDecimal("40"), new BigDecimal("35"), schemes);
        assertEquals(new BigDecimal("76.00"), res.totalPercent());
        assertEquals("A", res.letterGrade());
        assertEquals(ResultStatus.PASS, res.status());
    }

    @Test
    void fr32_boundaryPercentages() {
        assertEquals("F", engine.matchScheme(new BigDecimal("39.99"), schemes).getLetter());
        assertEquals("C", engine.matchScheme(new BigDecimal("40.00"), schemes).getLetter());
        assertEquals("C", engine.matchScheme(new BigDecimal("49.99"), schemes).getLetter());
        assertEquals("B", engine.matchScheme(new BigDecimal("50.00"), schemes).getLetter());
        assertEquals("A+", engine.matchScheme(new BigDecimal("89.99"), schemes).getLetter());
        assertEquals("O", engine.matchScheme(new BigDecimal("90.00"), schemes).getLetter());
    }

    @Test
    void fr34_finalExamMinimumRuleCausesFailEvenWhenOverallPasses() {
        var c1 = AssessmentComponent.builder().id(1L).name("Internal").maxMarks(new BigDecimal("50")).weightage(new BigDecimal("50")).finalExam(false).build();
        var c2 = AssessmentComponent.builder().id(2L).name("EndSem").maxMarks(new BigDecimal("100")).weightage(new BigDecimal("50")).finalExam(true).build();
        var marks = Map.of(
                1L, Mark.builder().marksObtained(new BigDecimal("50")).absent(false).build(), // 100% -> 50
                2L, Mark.builder().marksObtained(new BigDecimal("30")).absent(false).build()  // 30% (<35%) -> 15
        );
        var res = engine.evaluateCourse(List.of(c1, c2), marks, new BigDecimal("85"), false,
                new BigDecimal("75"), new BigDecimal("40"), new BigDecimal("35"), schemes);
        assertEquals(new BigDecimal("65.00"), res.totalPercent());
        assertEquals("F", res.letterGrade());
        assertEquals(new BigDecimal("0.0"), res.gradePoints());
        assertEquals(ResultStatus.FAIL, res.status());
    }

    @Test
    void fr21_absentComponentCountedAsZero() {
        var c1 = AssessmentComponent.builder().id(1L).name("Exam").maxMarks(new BigDecimal("100")).weightage(new BigDecimal("100")).finalExam(true).build();
        var marks = Map.of(1L, Mark.builder().marksObtained(null).absent(true).build());
        var res = engine.evaluateCourse(List.of(c1), marks, new BigDecimal("90"), false,
                new BigDecimal("75"), new BigDecimal("40"), new BigDecimal("35"), schemes);
        assertEquals(new BigDecimal("0.00"), res.totalPercent());
        assertEquals(ResultStatus.FAIL, res.status());
    }

    @Test
    void fr36_missingComponentYieldsIncomplete() {
        var c1 = AssessmentComponent.builder().id(1L).name("Int").maxMarks(new BigDecimal("20")).weightage(new BigDecimal("20")).finalExam(false).build();
        var c2 = AssessmentComponent.builder().id(2L).name("End").maxMarks(new BigDecimal("80")).weightage(new BigDecimal("80")).finalExam(true).build();
        var marks = Map.of(1L, Mark.builder().marksObtained(new BigDecimal("18")).absent(false).build());
        var res = engine.evaluateCourse(List.of(c1, c2), marks, new BigDecimal("90"), false,
                new BigDecimal("75"), new BigDecimal("40"), new BigDecimal("35"), schemes);
        assertEquals(ResultStatus.INCOMPLETE, res.status());
    }

    @Test
    void fr35_sgpaWithDifferentCreditsAndFailedCourse() {
        var items = List.of(
                new GradingEngine.CourseCreditPoint(new BigDecimal("4.0"), new BigDecimal("9.0"), ResultStatus.PASS),
                new GradingEngine.CourseCreditPoint(new BigDecimal("3.0"), new BigDecimal("8.0"), ResultStatus.PASS),
                new GradingEngine.CourseCreditPoint(new BigDecimal("3.0"), new BigDecimal("0.0"), ResultStatus.FAIL)
        );
        // (36 + 24 + 0) / 10 = 6.00
        assertEquals(new BigDecimal("6.00"), engine.calculateGpa(items));
    }

    @Test
    void fr45_competitionRankTies() {
        var ranks = engine.computeCompetitionRanks(List.of(
                new BigDecimal("9.50"), new BigDecimal("9.00"), new BigDecimal("9.00"), new BigDecimal("8.25")
        ));
        assertEquals(List.of(1, 2, 2, 4), ranks);
    }

    @Test
    void fr28_fr30_attendancePercentageAndDetention() {
        var attService = new AttendanceService(null, null, null, null, null, null, null, null, null);
        var records = List.of(
                AttendanceRecord.builder().status(AttendanceStatus.PRESENT).build(),
                AttendanceRecord.builder().status(AttendanceStatus.LATE).build(),
                AttendanceRecord.builder().status(AttendanceStatus.ABSENT).build(),
                AttendanceRecord.builder().status(AttendanceStatus.ON_LEAVE).build() // excluded
        );
        var calc = attService.calculatePercentage(records);
        assertEquals(3, calc.denominator());
        assertEquals(2, calc.presentOrLate());
        assertEquals(new BigDecimal("66.67"), calc.percentage());

        var c1 = AssessmentComponent.builder().id(1L).name("Exam").maxMarks(new BigDecimal("100")).weightage(new BigDecimal("100")).finalExam(true).build();
        var marks = Map.of(1L, Mark.builder().marksObtained(new BigDecimal("80")).absent(false).build());
        var res = engine.evaluateCourse(List.of(c1), marks, calc.percentage(), true,
                new BigDecimal("75"), new BigDecimal("40"), new BigDecimal("35"), schemes);
        assertEquals(ResultStatus.DETAINED, res.status());
    }
}
