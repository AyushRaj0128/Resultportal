package com.example.resultportal.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDateTime;

public class UserDtos {
    public record UserSummary(Long id, String email, Role role, boolean active, boolean mustChangePassword, LocalDateTime createdAt) {
        public static UserSummary from(User u) {
            return new UserSummary(u.getId(), u.getEmail(), u.getRole(), u.isActive(), u.isMustChangePassword(), u.getCreatedAt());
        }
    }

    public record CreateUserRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$", message = "Password must be at least 8 chars with a letter and a digit")
            String password,
            @NotNull Role role
    ) {}

    public record UpdateUserStatusRequest(@NotNull Boolean active) {}

    public record ResetPasswordRequest(
            @NotBlank @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$", message = "Password must be at least 8 chars with a letter and a digit")
            String newPassword
    ) {}
}
