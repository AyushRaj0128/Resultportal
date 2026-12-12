package com.example.resultportal.report;

import com.example.resultportal.user.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "report_documents")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReportDocument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "verification_code", nullable = false, unique = true, length = 40)
    private String verificationCode;

    @Column(name = "report_type", nullable = false, length = 40)
    private String reportType;

    @Column(name = "student_id")
    private Long studentId;

    @Column(name = "semester_id")
    private Long semesterId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "generated_by", nullable = false)
    private User generatedBy;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;
}
