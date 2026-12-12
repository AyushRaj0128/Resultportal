package com.example.resultportal.grading;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "grade_scheme")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GradeScheme {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 3)
    private String letter;

    @Column(name = "min_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal minPercent;

    @Column(name = "max_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxPercent;

    @Column(name = "grade_points", nullable = false, precision = 3, scale = 1)
    private BigDecimal gradePoints;

    @Column(name = "is_pass", nullable = false)
    private boolean pass;
}
