package com.example.resultportal.grading;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping("/grade-scheme")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public List<GradeScheme> getGradeScheme() {
        return settingsService.getGradeScheme();
    }

    @PutMapping("/grade-scheme")
    @PreAuthorize("hasRole('ADMIN')")
    public List<GradeScheme> updateGradeScheme(@RequestBody List<GradeScheme> items) {
        return settingsService.updateGradeScheme(items);
    }

    @GetMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> getSettings() {
        return settingsService.getAllSettings();
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> updateSettings(@RequestBody Map<String, String> updates) {
        return settingsService.updateSettings(updates);
    }
}
