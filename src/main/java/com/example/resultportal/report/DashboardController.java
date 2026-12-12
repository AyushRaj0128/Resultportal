package com.example.resultportal.report;

import com.example.resultportal.auth.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public DashboardService.AdminDashboardDto admin() {
        return dashboardService.getAdminDashboard();
    }

    @GetMapping("/teacher")
    @PreAuthorize("hasRole('TEACHER')")
    public DashboardService.TeacherDashboardDto teacher(@AuthenticationPrincipal CustomUserDetails principal) {
        return dashboardService.getTeacherDashboard(principal.getUserId());
    }

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public DashboardService.StudentDashboardDto student(@AuthenticationPrincipal CustomUserDetails principal) {
        return dashboardService.getStudentDashboard(principal.getUserId());
    }
}
