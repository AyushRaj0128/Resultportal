package com.example.resultportal.grading;

import com.example.resultportal.auth.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ResultController {

    private final ResultService resultService;

    @PostMapping("/semesters/{id}/results/process")
    @PreAuthorize("hasRole('ADMIN')")
    public ResultDtos.ProcessSummaryDto process(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal) {
        return resultService.processSemesterResults(id, principal.getUserId());
    }

    @GetMapping("/semesters/{id}/results")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ResultDtos.SemesterResultDto> getSemesterResults(
            @PathVariable Long id,
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) ResultStatus status
    ) {
        return resultService.getSemesterResults(id, programId, status);
    }

    @GetMapping("/students/{id}/results")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    public List<ResultDtos.SemesterResultDto> getStudentResults(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return resultService.getStudentResults(id, principal.getUserId(), principal.getRole());
    }

    @PostMapping("/marks/{markId}/revaluate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResultDtos.SemesterResultDto revaluate(
            @PathVariable Long markId,
            @Valid @RequestBody ResultDtos.RevaluateRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return resultService.revaluateMark(markId, req, principal.getUserId());
    }

    @GetMapping("/semesters/{id}/toppers")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ResultDtos.TopperDto> toppers(
            @PathVariable Long id,
            @RequestParam Long programId,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return resultService.getToppers(id, programId, limit);
    }
}
