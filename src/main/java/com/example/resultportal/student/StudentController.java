package com.example.resultportal.student;

import com.example.resultportal.academic.AcademicDtos;
import com.example.resultportal.auth.CustomUserDetails;
import com.example.resultportal.common.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public PageResponse<StudentDtos.StudentDto> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) StudentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "rollNumber") String sort,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return studentService.search(
                q, programId, semester, status,
                principal.getUserId(), principal.getRole(),
                PageRequest.of(page, Math.min(size, 100), Sort.by(sort).ascending())
        );
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentDtos.StudentDto me(@AuthenticationPrincipal CustomUserDetails principal) {
        return studentService.getMyProfile(principal.getUserId());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public StudentDtos.StudentDto getById(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal) {
        return studentService.getById(id, principal.getUserId(), principal.getRole());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentDtos.StudentDto create(
            @Valid @RequestBody StudentDtos.CreateStudentRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return studentService.create(req, principal.getUserId());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public StudentDtos.StudentDto update(
            @PathVariable Long id,
            @Valid @RequestBody StudentDtos.UpdateStudentRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return studentService.update(id, req, principal.getUserId());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal) {
        studentService.softDelete(id, principal.getUserId());
    }

    @PostMapping("/import")
    @PreAuthorize("hasRole('ADMIN')")
    public AcademicDtos.CsvImportResult importCsv(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return studentService.importCsv(file, principal.getUserId());
    }
}
