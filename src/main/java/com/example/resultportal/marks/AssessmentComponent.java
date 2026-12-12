package com.example.resultportal.marks;

import com.example.resultportal.academic.CourseOffering;
import com.example.resultportal.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "assessment_components")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AssessmentComponent extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offering_id", nullable = false)
    private CourseOffering offering;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(name = "max_marks", nullable = false, precision = 6, scale = 2)
    private BigDecimal maxMarks;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weightage;

    @Column(name = "is_final_exam", nullable = false)
    @Builder.Default
    private boolean finalExam = false;
}
