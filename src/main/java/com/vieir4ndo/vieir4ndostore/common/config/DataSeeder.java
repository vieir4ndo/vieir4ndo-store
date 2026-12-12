package com.vieir4ndo.vieir4ndostore.common.config;

import com.vieir4ndo.vieir4ndostore.user.domain.Role;
import com.vieir4ndo.vieir4ndostore.user.domain.User;
import com.vieir4ndo.vieir4ndostore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Seeds a default admin account on application startup (idempotent),
 * so the API is immediately usable for portfolio/demo purposes.
 *
 * Default credentials: admin / admin123 (change via env vars in production).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.existsByUsername("admin")) {
            return;
        }

        User admin = User.builder()
                .username("admin")
                .email("admin@vieir4ndo.store")
                .password(passwordEncoder.encode("admin123"))
                .fullName("Store Administrator")
                .enabled(true)
                .roles(Set.of(Role.ROLE_ADMIN, Role.ROLE_USER))
                .build();

        userRepository.save(admin);
        log.info("Seeded default admin user -> username: admin / password: admin123");
    }
}

