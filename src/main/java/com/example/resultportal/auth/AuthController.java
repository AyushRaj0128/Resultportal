package com.example.resultportal.auth;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public AuthDtos.LoginResponse login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody AuthDtos.ChangePasswordRequest req
    ) {
        authService.changePassword(principal.getUserId(), req);
    }

    @GetMapping("/me")
    public AuthDtos.UserInfo me(@AuthenticationPrincipal CustomUserDetails principal) {
        return authService.getMe(principal.getUserId());
    }
}
