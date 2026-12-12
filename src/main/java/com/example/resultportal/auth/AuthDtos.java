package com.example.resultportal.auth;

import com.example.resultportal.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class AuthDtos {
    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record LoginResponse(
            String token,
            long expiresIn,
            UserInfo user
    ) {}

    public record UserInfo(
            Long id,
            String email,
            Role role,
            boolean mustChangePassword
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$", message = "Password must be at least 8 chars with a letter and a digit")
            String newPassword
    ) {}
}
