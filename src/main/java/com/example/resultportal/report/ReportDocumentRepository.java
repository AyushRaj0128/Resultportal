package com.example.resultportal.report;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReportDocumentRepository extends JpaRepository<ReportDocument, Long> {
    Optional<ReportDocument> findByVerificationCode(String verificationCode);
}
