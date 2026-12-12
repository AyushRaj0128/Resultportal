package com.example.resultportal.report;

import com.example.resultportal.auth.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final PdfReportService pdfReportService;
    private final ExcelCsvReportService excelCsvReportService;

    @GetMapping("/students/{id}/report-card")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    public ResponseEntity<byte[]> reportCard(
            @PathVariable Long id,
            @RequestParam Long semesterId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        byte[] pdf = pdfReportService.generateReportCard(id, semesterId, principal.getUserId(), principal.getRole());
        return fileResponse(pdf, "report-card-" + id + ".pdf", MediaType.APPLICATION_PDF);
    }

    @GetMapping("/students/{id}/transcript")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    public ResponseEntity<byte[]> transcript(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal) {
        byte[] pdf = pdfReportService.generateTranscript(id, principal.getUserId(), principal.getRole());
        return fileResponse(pdf, "transcript-" + id + ".pdf", MediaType.APPLICATION_PDF);
    }

    @GetMapping("/class-result")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> classResult(@RequestParam Long semesterId, @RequestParam(required = false) Long programId) {
        byte[] xlsx = excelCsvReportService.generateClassResultXlsx(semesterId, programId);
        return fileResponse(xlsx, "class-result-sem-" + semesterId + ".xlsx",
                MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    @GetMapping("/offerings/{id}/course-report")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<byte[]> courseReport(
            @PathVariable Long id,
            @RequestParam(defaultValue = "pdf") String format,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        if ("xlsx".equalsIgnoreCase(format)) {
            byte[] xlsx = excelCsvReportService.generateCourseReportXlsx(id, principal.getUserId(), principal.getRole());
            return fileResponse(xlsx, "course-report-" + id + ".xlsx",
                    MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        }
        byte[] pdf = pdfReportService.generateCourseReportPdf(id, principal.getUserId(), principal.getRole());
        return fileResponse(pdf, "course-report-" + id + ".pdf", MediaType.APPLICATION_PDF);
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<byte[]> attendanceExport(
            @RequestParam Long offeringId,
            @RequestParam(defaultValue = "xlsx") String format,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        byte[] data = excelCsvReportService.generateAttendanceExport(offeringId, format, principal.getUserId(), principal.getRole());
        boolean csv = "csv".equalsIgnoreCase(format);
        return fileResponse(data, "attendance-" + offeringId + (csv ? ".csv" : ".xlsx"),
                csv ? MediaType.parseMediaType("text/csv")
                    : MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    @GetMapping("/students/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> studentsExport(@RequestParam(defaultValue = "csv") String format) {
        byte[] data = excelCsvReportService.generateStudentsExport(format);
        boolean csv = "csv".equalsIgnoreCase(format);
        return fileResponse(data, "students." + (csv ? "csv" : "xlsx"),
                csv ? MediaType.parseMediaType("text/csv")
                    : MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    private ResponseEntity<byte[]> fileResponse(byte[] bytes, String filename, MediaType mediaType) {
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(bytes);
    }
}
