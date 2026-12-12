package com.example.resultportal.teacher;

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

import java.util.List;

@RestController
@RequestMapping("/api/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<TeacherDtos.TeacherDto> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return teacherService.list(PageRequest.of(page, Math.min(size, 100), Sort.by("id").descending()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherDtos.TeacherDto create(@Valid @RequestBody TeacherDtos.CreateTeacherRequest req) {
        return teacherService.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherDtos.TeacherDto update(@PathVariable Long id, @Valid @RequestBody TeacherDtos.UpdateTeacherRequest req) {
        return teacherService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable Long id) {
        teacherService.deactivate(id);
    }

    @GetMapping("/me/offerings")
    @PreAuthorize("hasRole('TEACHER')")
    public List<AcademicDtos.OfferingDto> myOfferings(@AuthenticationPrincipal CustomUserDetails principal) {
        return teacherService.getMyOfferings(principal.getUserId());
    }
}
