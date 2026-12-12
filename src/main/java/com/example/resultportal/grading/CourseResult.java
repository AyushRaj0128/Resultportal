package com.example.resultportal.grading;

import com.example.resultportal.academic.Enrollment;
import com.example.resultportal.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "course_results")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CourseResult extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false, unique = true)
    private Enrollment enrollment;

    @Column(name = "total_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal totalPercent;

    @Column(name = "letter_grade", nullable = false, length = 3)
    private String letterGrade;

    @Column(name = "grade_points", nullable = false, precision = 3, scale = 1)
    private BigDecimal gradePoints;

    @Column(name = "attendance_percent", precision = 5, scale = 2)
    private BigDecimal attendancePercent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResultStatus status;

    @Column(nullable = false)
    @Builder.Default
    private boolean superseded = false;

    @Version
    @Column(nullable = false)
    @Builder.Default
    private Long version = 0L;

    @Column(name = "processed_at", nullable = false)
    private LocalDateTime processedAt;
}
