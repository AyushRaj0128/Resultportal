package com.example.resultportal.auth;

import com.example.resultportal.audit.AuditService;
import com.example.resultportal.common.BadRequestException;
import com.example.resultportal.common.ResourceNotFoundException;
import com.example.resultportal.user.User;
import com.example.resultportal.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    @Transactional(noRollbackFor = {BadCredentialsException.class, LockedException.class})
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailAndDeletedAtIsNull(email)
                .orElseThrow(() -> {
                    auditService.log(null, "LOGIN_FAILED", "USER", null, Map.of("email", email, "reason", "not_found"));
                    return new BadCredentialsException("Invalid email or password");
                });

        if (!user.isActive()) {
            throw new BadCredentialsException("Account is deactivated");
        }

        if (user.getLockedUntil() != null) {
            if (user.getLockedUntil().isAfter(LocalDateTime.now())) {
                throw new LockedException("Account is locked due to too many failed attempts. Try again later.");
            } else {
                user.setLockedUntil(null);
                user.setFailedAttempts(0);
            }
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
            }
            userRepository.save(user);
            auditService.log(user.getId(), "LOGIN_FAILED", "USER", user.getId(), Map.of("attempts", attempts));
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                throw new LockedException("Account locked for 15 minutes after 5 failed attempts");
            }
            throw new BadCredentialsException("Invalid email or password");
        }

        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        CustomUserDetails details = new CustomUserDetails(user);
        String token = jwtService.generateToken(details);
        auditService.log(user.getId(), "LOGIN_SUCCESS", "USER", user.getId(), Map.of("email", email));

        return new AuthDtos.LoginResponse(
                token,
                jwtService.getExpirySeconds(),
                new AuthDtos.UserInfo(user.getId(), user.getEmail(), user.getRole(), user.isMustChangePassword())
        );
    }

    @Transactional
    public void changePassword(Long userId, AuthDtos.ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
        auditService.log(userId, "CHANGE_PASSWORD", "USER", userId, Map.of("email", user.getEmail()));
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserInfo getMe(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return new AuthDtos.UserInfo(user.getId(), user.getEmail(), user.getRole(), user.isMustChangePassword());
    }
}
