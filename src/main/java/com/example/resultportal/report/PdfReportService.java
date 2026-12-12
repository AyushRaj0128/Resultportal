package com.example.resultportal.report;

import com.example.resultportal.academic.*;
import com.example.resultportal.common.*;
import com.example.resultportal.grading.*;
import com.example.resultportal.marks.*;
import com.example.resultportal.student.*;
import com.example.resultportal.user.Role;
import com.example.resultportal.user.UserRepository;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PdfReportService {

    private final StudentRepository studentRepository;
    private final SemesterRepository semesterRepository;
    private final SemesterResultRepository semesterResultRepository;
    private final CourseResultRepository courseResultRepository;
    private final ReportDocumentRepository reportDocumentRepository;
    private final UserRepository userRepository;
    private final SettingsService settingsService;
    private final MarksService marksService;

    @Transactional
    public byte[] generateReportCard(Long studentId, Long semesterId, Long actorUserId, Role role) {
        Student student = studentRepository.findByIdAndDeletedAtIsNull(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (role == Role.STUDENT && !student.getUser().getId().equals(actorUserId)) {
            throw new ForbiddenException("Students can only download their own report card");
        }
        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found"));
        if (role == Role.STUDENT && semester.getStatus() != SemesterStatus.PUBLISHED) {
            throw new ForbiddenException("Report card is available only after results are PUBLISHED");
        }
        SemesterResult sr = semesterResultRepository.findByStudentIdAndSemesterId(studentId, semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester result not processed yet"));
        List<CourseResult> courses = courseResultRepository.findByStudentIdAndSemesterId(studentId, semesterId);

        String verifyCode = createVerificationRecord("REPORT_CARD", studentId, semesterId, actorUserId);
        String instName = settingsService.getString("institution.name", "Demo Institute of Technology");

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.DARK_GRAY);
            Font subTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.BLACK);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9);
            Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

            Paragraph header = new Paragraph(instName, titleFont);
            header.setAlignment(Element.ALIGN_CENTER);
            doc.add(header);

            Paragraph sub = new Paragraph("SEMESTER REPORT CARD (" + semester.getAcademicYear() + " - Term " + semester.getTermNumber() + ")", subTitleFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            sub.setSpacingAfter(12);
            doc.add(sub);

            PdfPTable info = new PdfPTable(4);
            info.setWidthPercentage(100);
            info.setSpacingAfter(12);
            addCell(info, "Name:", labelFont);
            addCell(info, student.getFirstName() + " " + student.getLastName(), bodyFont);
            addCell(info, "Roll No:", labelFont);
            addCell(info, student.getRollNumber(), bodyFont);
            addCell(info, "Program:", labelFont);
            addCell(info, student.getProgram().getName(), bodyFont);
            addCell(info, "DOB:", labelFont);
            addCell(info, String.valueOf(student.getDateOfBirth()), bodyFont);
            doc.add(info);

            PdfPTable table = new PdfPTable(new float[]{1.4f, 3.2f, 1.0f, 1.2f, 1.0f, 1.0f, 1.2f, 1.2f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(12);
            String[] cols = {"Code", "Course Title", "Credits", "Total %", "Grade", "Points", "Att %", "Status"};
            for (String c : cols) {
                PdfPCell cell = new PdfPCell(new Phrase(c, labelFont));
                cell.setBackgroundColor(new Color(230, 236, 245));
                cell.setPadding(5);
                table.addCell(cell);
            }
            for (CourseResult cr : courses) {
                addCell(table, cr.getEnrollment().getOffering().getCourse().getCode(), bodyFont);
                addCell(table, cr.getEnrollment().getOffering().getCourse().getTitle(), bodyFont);
                addCell(table, String.valueOf(cr.getEnrollment().getOffering().getCourse().getCredits()), bodyFont);
                addCell(table, String.valueOf(cr.getTotalPercent()), bodyFont);
                addCell(table, cr.getLetterGrade(), bodyFont);
                addCell(table, String.valueOf(cr.getGradePoints()), bodyFont);
                addCell(table, cr.getAttendancePercent() == null ? "-" : cr.getAttendancePercent() + "%", bodyFont);
                addCell(table, cr.getStatus().name(), bodyFont);
            }
            doc.add(table);

            PdfPTable summary = new PdfPTable(4);
            summary.setWidthPercentage(100);
            summary.setSpacingAfter(16);
            addCell(summary, "Total Credits: " + sr.getTotalCredits(), labelFont);
            addCell(summary, "Earned Credits: " + sr.getEarnedCredits(), labelFont);
            addCell(summary, "SGPA: " + sr.getSgpa() + " | CGPA: " + sr.getCgpa(), labelFont);
            addCell(summary, "Result: " + sr.getStatus().name(), labelFont);
            doc.add(summary);

            String nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            doc.add(new Paragraph("Generated: " + nowStr + " | Verification Code: " + verifyCode, smallFont));
            doc.add(new Paragraph("Verify at: /api/public/verify/" + verifyCode + " — Computer generated report.", smallFont));
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF report card", e);
        }
    }

    @Transactional
    public byte[] generateTranscript(Long studentId, Long actorUserId, Role role) {
        Student student = studentRepository.findByIdAndDeletedAtIsNull(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        if (role == Role.STUDENT && !student.getUser().getId().equals(actorUserId)) {
            throw new ForbiddenException("Students can only download their own transcript");
        }
        List<SemesterResult> sems = semesterResultRepository.findByStudentIdOrderBySemesterTermNumberAsc(studentId)
                .stream()
                .filter(sr -> role != Role.STUDENT || sr.getSemester().getStatus() == SemesterStatus.PUBLISHED)
                .toList();
        String verifyCode = createVerificationRecord("TRANSCRIPT", studentId, null, actorUserId);
        String instName = settingsService.getString("institution.name", "Demo Institute of Technology");

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9);

            Paragraph header = new Paragraph(instName + "\nCONSOLIDATED TRANSCRIPT", titleFont);
            header.setAlignment(Element.ALIGN_CENTER);
            header.setSpacingAfter(14);
            doc.add(header);

            doc.add(new Paragraph("Student: " + student.getFirstName() + " " + student.getLastName()
                    + " (" + student.getRollNumber() + ") | Program: " + student.getProgram().getName(), bodyFont));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            for (String h : new String[]{"Academic Year", "Term", "Total Credits", "Earned Credits", "SGPA", "Status"}) {
                PdfPCell c = new PdfPCell(new Phrase(h, labelFont));
                c.setBackgroundColor(new Color(230, 236, 245));
                c.setPadding(5);
                table.addCell(c);
            }
            String finalCgpa = "0.00";
            for (SemesterResult sr : sems) {
                addCell(table, sr.getSemester().getAcademicYear(), bodyFont);
                addCell(table, "Sem " + sr.getSemester().getTermNumber(), bodyFont);
                addCell(table, String.valueOf(sr.getTotalCredits()), bodyFont);
                addCell(table, String.valueOf(sr.getEarnedCredits()), bodyFont);
                addCell(table, String.valueOf(sr.getSgpa()), bodyFont);
                addCell(table, sr.getStatus().name(), bodyFont);
                finalCgpa = String.valueOf(sr.getCgpa());
            }
            doc.add(table);
            doc.add(new Paragraph("\nFinal CGPA: " + finalCgpa, labelFont));
            doc.add(new Paragraph("Verification Code: " + verifyCode, bodyFont));
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate transcript PDF", e);
        }
    }

    @Transactional
    public byte[] generateCourseReportPdf(Long offeringId, Long actorUserId, Role role) {
        MarksDtos.OfferingMarksGridDto grid = marksService.getMarksGrid(offeringId, actorUserId, role);
        MarksDtos.CourseStatsDto stats = marksService.getCourseStats(offeringId, actorUserId, role);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 30, 30, 30, 30);
            PdfWriter.getInstance(doc, out);
            doc.open();
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9);

            doc.add(new Paragraph("Course Report: " + grid.courseCode() + " - " + grid.courseTitle(), titleFont));
            doc.add(new Paragraph("Avg: " + stats.averagePercent() + "% | High: " + stats.highestPercent()
                    + "% | Low: " + stats.lowestPercent() + "% | Pass %: " + stats.passPercentage() + "%", bodyFont));
            doc.add(new Paragraph(" "));

            int colCount = 2 + grid.components().size();
            PdfPTable table = new PdfPTable(colCount);
            table.setWidthPercentage(100);
            addCell(table, "Roll No", labelFont);
            addCell(table, "Student Name", labelFont);
            for (var comp : grid.components()) {
                addCell(table, comp.name() + " (/" + comp.maxMarks() + ")", labelFont);
            }
            for (var row : grid.rows()) {
                addCell(table, row.rollNumber(), bodyFont);
                addCell(table, row.studentName(), bodyFont);
                for (var comp : grid.components()) {
                    var cell = row.marksByComponent().get(comp.id());
                    String val = cell == null ? "-" : (cell.absent() ? "ABSENT" : String.valueOf(cell.marksObtained()));
                    addCell(table, val, bodyFont);
                }
            }
            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate course report PDF", e);
        }
    }

    private String createVerificationRecord(String type, Long studentId, Long semesterId, Long actorUserId) {
        String code = "VER-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        reportDocumentRepository.save(ReportDocument.builder()
                .verificationCode(code)
                .reportType(type)
                .studentId(studentId)
                .semesterId(semesterId)
                .generatedBy(userRepository.getReferenceById(actorUserId))
                .generatedAt(LocalDateTime.now())
                .build());
        return code;
    }

    private void addCell(PdfPTable table, String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(text == null ? "" : text, font));
        c.setPadding(4);
        table.addCell(c);
    }
}
