package com.example.resultportal.report;

import com.example.resultportal.attendance.AttendanceDtos;
import com.example.resultportal.attendance.AttendanceService;
import com.example.resultportal.grading.*;
import com.example.resultportal.marks.MarksDtos;
import com.example.resultportal.marks.MarksService;
import com.example.resultportal.student.Student;
import com.example.resultportal.student.StudentRepository;
import com.example.resultportal.user.Role;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ExcelCsvReportService {

    private final ResultService resultService;
    private final MarksService marksService;
    private final AttendanceService attendanceService;
    private final StudentRepository studentRepository;

    @Transactional(readOnly = true)
    public byte[] generateClassResultXlsx(Long semesterId, Long programId) {
        List<ResultDtos.SemesterResultDto> results = resultService.getSemesterResults(semesterId, programId, null);
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // Sheet 1: Summary
            Sheet summary = wb.createSheet("Summary");
            long passCount = results.stream().filter(r -> r.status() == ResultStatus.PASS).count();
            long failCount = results.stream().filter(r -> r.status() == ResultStatus.FAIL).count();
            BigDecimal avgSgpa = results.isEmpty() ? BigDecimal.ZERO
                    : results.stream().map(ResultDtos.SemesterResultDto::sgpa).reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(results.size()), 2, RoundingMode.HALF_UP);
            writeRow(summary, 0, "Total Students", String.valueOf(results.size()));
            writeRow(summary, 1, "Passed", String.valueOf(passCount));
            writeRow(summary, 2, "Failed", String.valueOf(failCount));
            writeRow(summary, 3, "Average SGPA", String.valueOf(avgSgpa));

            // Sheet 2: Results
            Sheet sheet = wb.createSheet("Results");
            sheet.createFreezePane(0, 1);
            List<String> courseCodes = results.isEmpty() ? List.of()
                    : results.get(0).courses().stream().map(ResultDtos.CourseResultDto::courseCode).toList();
            Row header = sheet.createRow(0);
            int col = 0;
            header.createCell(col++).setCellValue("Roll No");
            header.createCell(col++).setCellValue("Student Name");
            for (String code : courseCodes) {
                header.createCell(col++).setCellValue(code + " %");
                header.createCell(col++).setCellValue(code + " Grade");
            }
            header.createCell(col++).setCellValue("SGPA");
            header.createCell(col++).setCellValue("Status");
            header.createCell(col).setCellValue("Rank");

            int statusColIdx = 2 + courseCodes.size() * 2 + 1;
            int rIdx = 1;
            for (var sr : results) {
                Row row = sheet.createRow(rIdx++);
                int c = 0;
                row.createCell(c++).setCellValue(sr.rollNumber());
                row.createCell(c++).setCellValue(sr.studentName());
                Map<String, ResultDtos.CourseResultDto> map = new HashMap<>();
                sr.courses().forEach(cr -> map.put(cr.courseCode(), cr));
                for (String code : courseCodes) {
                    var cr = map.get(code);
                    row.createCell(c++).setCellValue(cr == null ? "-" : String.valueOf(cr.totalPercent()));
                    row.createCell(c++).setCellValue(cr == null ? "-" : cr.letterGrade());
                }
                row.createCell(c++).setCellValue(sr.sgpa().doubleValue());
                row.createCell(c++).setCellValue(sr.status().name());
                row.createCell(c).setCellValue(sr.rankInProgram() == null ? "" : String.valueOf(sr.rankInProgram()));
            }
            if (rIdx > 1) {
                SheetConditionalFormatting scf = sheet.getSheetConditionalFormatting();
                ConditionalFormattingRule failRule = scf.createConditionalFormattingRule(ComparisonOperator.EQUAL, "\"FAIL\"");
                PatternFormatting fill = failRule.createPatternFormatting();
                fill.setFillBackgroundColor(IndexedColors.ROSE.getIndex());
                fill.setFillPattern(PatternFormatting.SOLID_FOREGROUND);
                scf.addConditionalFormatting(new CellRangeAddress[]{new CellRangeAddress(1, rIdx - 1, statusColIdx, statusColIdx)}, failRule);
            }

            // Sheet 3: Grade Distribution
            Sheet dist = wb.createSheet("Grade Distribution");
            writeRow(dist, 0, "Course Code", "Grade", "Count");
            Map<String, Map<String, Long>> counts = new LinkedHashMap<>();
            for (var sr : results) {
                for (var cr : sr.courses()) {
                    counts.computeIfAbsent(cr.courseCode(), k -> new LinkedHashMap<>())
                            .merge(cr.letterGrade(), 1L, Long::sum);
                }
            }
            int dRow = 1;
            for (var e : counts.entrySet()) {
                for (var g : e.getValue().entrySet()) {
                    writeRow(dist, dRow++, e.getKey(), g.getKey(), String.valueOf(g.getValue()));
                }
            }

            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate class result Excel", e);
        }
    }

    @Transactional(readOnly = true)
    public byte[] generateCourseReportXlsx(Long offeringId, Long userId, Role role) {
        MarksDtos.OfferingMarksGridDto grid = marksService.getMarksGrid(offeringId, userId, role);
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(grid.courseCode());
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Roll No");
            header.createCell(1).setCellValue("Student Name");
            int c = 2;
            for (var comp : grid.components()) {
                header.createCell(c++).setCellValue(comp.name());
            }
            int r = 1;
            for (var rowDto : grid.rows()) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(rowDto.rollNumber());
                row.createCell(1).setCellValue(rowDto.studentName());
                int col = 2;
                for (var comp : grid.components()) {
                    var cell = rowDto.marksByComponent().get(comp.id());
                    row.createCell(col++).setCellValue(cell == null ? "-" : (cell.absent() ? "ABSENT" : String.valueOf(cell.marksObtained())));
                }
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate course report Excel", e);
        }
    }

    @Transactional(readOnly = true)
    public byte[] generateAttendanceExport(Long offeringId, String format, Long userId, Role role) {
        List<AttendanceDtos.OfferingAttendanceSummaryDto> list = attendanceService.getOfferingSummary(offeringId, userId, role);
        if ("csv".equalsIgnoreCase(format)) {
            StringBuilder sb = new StringBuilder("RollNumber,StudentName,TotalSessions,PresentOrLate,OnLeave,Percentage,Shortage\n");
            for (var item : list) {
                sb.append(item.rollNumber()).append(',')
                  .append('"').append(item.studentName()).append('"').append(',')
                  .append(item.totalSessions()).append(',')
                  .append(item.presentOrLate()).append(',')
                  .append(item.onLeave()).append(',')
                  .append(item.percentage()).append(',')
                  .append(item.shortage()).append('\n');
            }
            return sb.toString().getBytes(StandardCharsets.UTF_8);
        }
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Attendance");
            writeRow(sheet, 0, "Roll Number", "Student Name", "Total Sessions", "Present/Late", "On Leave", "Percentage", "Shortage");
            int r = 1;
            for (var item : list) {
                writeRow(sheet, r++, item.rollNumber(), item.studentName(),
                        String.valueOf(item.totalSessions()), String.valueOf(item.presentOrLate()),
                        String.valueOf(item.onLeave()), String.valueOf(item.percentage()), String.valueOf(item.shortage()));
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate attendance Excel", e);
        }
    }

    @Transactional(readOnly = true)
    public byte[] generateStudentsExport(String format) {
        List<Student> students = studentRepository.findAllByDeletedAtIsNullOrderByRollNumberAsc();
        if ("csv".equalsIgnoreCase(format)) {
            StringBuilder sb = new StringBuilder("RollNumber,FirstName,LastName,Email,Program,Semester,Status\n");
            for (Student s : students) {
                sb.append(s.getRollNumber()).append(',')
                  .append(s.getFirstName()).append(',')
                  .append(s.getLastName()).append(',')
                  .append(s.getUser().getEmail()).append(',')
                  .append(s.getProgram().getCode()).append(',')
                  .append(s.getCurrentSemester()).append(',')
                  .append(s.getStatus().name()).append('\n');
            }
            return sb.toString().getBytes(StandardCharsets.UTF_8);
        }
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Students");
            writeRow(sheet, 0, "Roll Number", "First Name", "Last Name", "Email", "Program", "Semester", "Status");
            int r = 1;
            for (Student s : students) {
                writeRow(sheet, r++, s.getRollNumber(), s.getFirstName(), s.getLastName(),
                        s.getUser().getEmail(), s.getProgram().getCode(),
                        String.valueOf(s.getCurrentSemester()), s.getStatus().name());
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate students Excel", e);
        }
    }

    private void writeRow(Sheet sheet, int rowIdx, String... values) {
        Row row = sheet.createRow(rowIdx);
        for (int i = 0; i < values.length; i++) {
            row.createCell(i).setCellValue(values[i]);
        }
    }
}
