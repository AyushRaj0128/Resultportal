package com.example.resultportal.user;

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

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public PageResponse<UserDtos.UserSummary> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return userService.listUsers(PageRequest.of(page, Math.min(size, 100), Sort.by("id").descending()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDtos.UserSummary create(
            @Valid @RequestBody UserDtos.CreateUserRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return userService.createUser(req, principal.getUserId());
    }

    @PatchMapping("/{id}/status")
    public UserDtos.UserSummary updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UserDtos.UpdateUserStatusRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return userService.updateStatus(id, req.active(), principal.getUserId());
    }

    @PostMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody UserDtos.ResetPasswordRequest req,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        userService.resetPassword(id, req.newPassword(), principal.getUserId());
    }
}
