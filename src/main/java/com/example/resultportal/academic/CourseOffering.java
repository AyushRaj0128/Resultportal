package com.example.resultportal.academic;

import com.example.resultportal.common.BaseEntity;
import com.example.resultportal.teacher.Teacher;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "course_offerings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CourseOffering extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @Column(nullable = false, length = 10)
    @Builder.Default
    private String section = "A";
}
