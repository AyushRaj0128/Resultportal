package com.example.resultportal.marks;

import com.example.resultportal.academic.AcademicDtos;
import com.example.resultportal.auth.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MarksController {

    private final MarksService marksService;

    @GetMapping("/offerings/{id}/components")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<MarksDtos.ComponentDto> listComponents(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal) {
        return marksService.listComponents(id, principal.getUserId(), principal.getRole());
    }

    @PostMapping("/offerings/{id}/components")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @ResponseStatus(HttpStatus.CREATED)
    public MarksDtos.ComponentDto addComponent(
            @PathVariable Long id,
            @Valid @RequestBody MarksDtos.ComponentRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return marksService.addComponent(id, req, principal.getUserId(), principal.getRole());
    }

    @GetMapping("/offerings/{id}/marks")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public MarksDtos.OfferingMarksGridDto getMarksGrid(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal) {
        return marksService.getMarksGrid(id, principal.getUserId(), principal.getRole());
    }

    @PutMapping("/offerings/{id}/marks")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveBulkMarks(
            @PathVariable Long id,
            @Valid @RequestBody MarksDtos.BulkMarksRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        marksService.saveBulkMarks(id, req, principal.getUserId(), principal.getRole());
    }

    @PostMapping("/offerings/{id}/marks/import")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public AcademicDtos.CsvImportResult importMarks(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return marksService.importMarksCsv(id, file, principal.getUserId(), principal.getRole());
    }

    @GetMapping("/offerings/{id}/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public MarksDtos.CourseStatsDto getStats(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal) {
        return marksService.getCourseStats(id, principal.getUserId(), principal.getRole());
    }

    @GetMapping("/students/{id}/marks")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    public List<MarksDtos.StudentCourseMarksDto> getStudentMarks(
            @PathVariable Long id,
            @RequestParam Long semesterId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return marksService.getStudentMarks(id, semesterId, principal.getUserId(), principal.getRole());
    }
}
