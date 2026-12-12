package com.example.resultportal.report;

import com.example.resultportal.common.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicVerifyController {

    private final ReportDocumentRepository reportDocumentRepository;

    public record VerifyResponse(boolean valid, String verificationCode, String reportType, LocalDateTime generatedAt) {}

    @GetMapping("/verify/{code}")
    public VerifyResponse verify(@PathVariable String code) {
        ReportDocument doc = reportDocumentRepository.findByVerificationCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Verification code not found: " + code));
        return new VerifyResponse(true, doc.getVerificationCode(), doc.getReportType(), doc.getGeneratedAt());
    }
}
