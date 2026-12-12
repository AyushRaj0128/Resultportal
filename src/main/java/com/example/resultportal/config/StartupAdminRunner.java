package com.example.resultportal.config;

import com.example.resultportal.user.Role;
import com.example.resultportal.user.User;
import com.example.resultportal.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class StartupAdminRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Override
    public void run(String... args) {
        String email = appProperties.getAdmin().getEmail();
        String password = appProperties.getAdmin().getPassword();
        if (email != null && !email.isBlank() && password != null && !password.isBlank()) {
            String normalized = email.trim().toLowerCase();
            if (!userRepository.existsByEmail(normalized)) {
                User admin = User.builder()
                        .email(normalized)
                        .passwordHash(passwordEncoder.encode(password))
                        .role(Role.ADMIN)
                        .active(true)
                        .mustChangePassword(false)
                        .build();
                userRepository.save(admin);
                log.info("Seeded initial ADMIN user: {}", normalized);
            }
        }
    }
}
