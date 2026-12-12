package com.example.resultportal.academic;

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

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AcademicController {

    private final AcademicService academicService;

    // Departments
    @GetMapping("/departments")
    public List<AcademicDtos.DepartmentDto> listDepartments() { return academicService.listDepartments(); }

    @PostMapping("/departments")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AcademicDtos.DepartmentDto createDepartment(@Valid @RequestBody AcademicDtos.DepartmentRequest req) {
        return academicService.createDepartment(req);
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AcademicDtos.DepartmentDto updateDepartment(@PathVariable Long id, @Valid @RequestBody AcademicDtos.DepartmentRequest req) {
        return academicService.updateDepartment(id, req);
    }

    // Programs
    @GetMapping("/programs")
    public List<AcademicDtos.ProgramDto> listPrograms() { return academicService.listPrograms(); }

    @PostMapping("/programs")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AcademicDtos.ProgramDto createProgram(@Valid @RequestBody AcademicDtos.ProgramRequest req) {
        return academicService.createProgram(req);
    }

    @PutMapping("/programs/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AcademicDtos.ProgramDto updateProgram(@PathVariable Long id, @Valid @RequestBody AcademicDtos.ProgramRequest req) {
        return academicService.updateProgram(id, req);
    }

    // Semesters
    @GetMapping("/semesters")
    public List<AcademicDtos.SemesterDto> listSemesters() { return academicService.listSemesters(); }

    @PostMapping("/semesters")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AcademicDtos.SemesterDto createSemester(@Valid @RequestBody AcademicDtos.SemesterRequest req) {
        return academicService.createSemester(req);
    }

    @PatchMapping("/semesters/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public AcademicDtos.SemesterDto updateSemesterStatus(
            @PathVariable Long id,
            @Valid @RequestBody AcademicDtos.SemesterStatusRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return academicService.updateSemesterStatus(id, req, principal.getUserId());
    }

    // Courses
    @GetMapping("/courses")
    public PageResponse<AcademicDtos.CourseDto> listCourses(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return academicService.listCourses(PageRequest.of(page, Math.min(size, 100), Sort.by("code").ascending()));
    }

    @PostMapping("/courses")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AcademicDtos.CourseDto createCourse(@Valid @RequestBody AcademicDtos.CourseRequest req) {
        return academicService.createCourse(req);
    }

    @PutMapping("/courses/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AcademicDtos.CourseDto updateCourse(@PathVariable Long id, @Valid @RequestBody AcademicDtos.CourseRequest req) {
        return academicService.updateCourse(id, req);
    }

    @DeleteMapping("/courses/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable Long id) {
        academicService.deleteCourse(id);
    }

    // Offerings
    @GetMapping("/offerings")
    public List<AcademicDtos.OfferingDto> listOfferings() { return academicService.listOfferings(); }

    @PostMapping("/offerings")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AcademicDtos.OfferingDto createOffering(@Valid @RequestBody AcademicDtos.OfferingRequest req) {
        return academicService.createOffering(req);
    }

    // Enrollments
    @GetMapping("/offerings/{id}/enrollments")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<AcademicDtos.EnrollmentDto> listEnrollments(@PathVariable Long id) {
        return academicService.listEnrollments(id);
    }

    @PostMapping("/offerings/{id}/enrollments")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public List<AcademicDtos.EnrollmentDto> enroll(@PathVariable Long id, @Valid @RequestBody AcademicDtos.EnrollRequest req) {
        return academicService.enrollStudents(id, req.studentIds());
    }

    @PostMapping("/offerings/{id}/enrollments/import")
    @PreAuthorize("hasRole('ADMIN')")
    public AcademicDtos.CsvImportResult importEnrollments(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return academicService.importEnrollmentsCsv(id, file);
    }
}
