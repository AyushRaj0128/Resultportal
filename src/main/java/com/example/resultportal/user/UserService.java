package com.example.resultportal.user;

import com.example.resultportal.audit.AuditService;
import com.example.resultportal.common.ConflictException;
import com.example.resultportal.common.PageResponse;
import com.example.resultportal.common.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public PageResponse<UserDtos.UserSummary> listUsers(Pageable pageable) {
        return PageResponse.from(userRepository.findAllByDeletedAtIsNull(pageable).map(UserDtos.UserSummary::from));
    }

    @Transactional
    public UserDtos.UserSummary createUser(UserDtos.CreateUserRequest req, Long actorUserId) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already exists: " + email);
        }
        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(req.password()))
                .role(req.role())
                .active(true)
                .mustChangePassword(false)
                .build();
        user = userRepository.save(user);
        auditService.log(actorUserId, "CREATE_USER", "USER", user.getId(), Map.of("email", email, "role", req.role()));
        return UserDtos.UserSummary.from(user);
    }

    @Transactional
    public UserDtos.UserSummary updateStatus(Long id, boolean active, Long actorUserId) {
        User user = userRepository.findById(id)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setActive(active);
        if (active) {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
        }
        user = userRepository.save(user);
        auditService.log(actorUserId, active ? "ACTIVATE_USER" : "DEACTIVATE_USER", "USER", id, Map.of("active", active));
        return UserDtos.UserSummary.from(user);
    }

    @Transactional
    public void resetPassword(Long id, String newPassword, Long actorUserId) {
        User user = userRepository.findById(id)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(true);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        auditService.log(actorUserId, "RESET_PASSWORD", "USER", id, Map.of("email", user.getEmail()));
    }
}
