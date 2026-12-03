package com.fraud.detection.config;

import com.fraud.detection.entity.User;
import com.fraud.detection.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Seeds the three default accounts on first startup:
 *   admin         / admin123        (ADMIN)
 *   manager       / manager123      (MANAGER / SUPERVISOR)
 *   investigator  / investigator123 (INVESTIGATOR)
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seed("admin", "admin@example.com", "admin123", User.Role.ADMIN);
        seed("manager", "manager@example.com", "manager123", User.Role.MANAGER);
        seed("investigator", "investigator@example.com", "investigator123", User.Role.INVESTIGATOR);
        linkSeededInvestigatorToManager();
    }

    /**
     * Ensures the seeded investigator belongs to the seeded manager team.
     * Idempotent: existing databases are upgraded in place.
     */
    private void linkSeededInvestigatorToManager() {
        User manager = userRepository.findByUsername("manager").orElse(null);
        User investigator = userRepository.findByUsername("investigator").orElse(null);
        if (manager != null && investigator != null && investigator.getManagerId() == null) {
            investigator.setManagerId(manager.getId());
            userRepository.save(investigator);
            log.info("Linked seeded investigator to seeded manager team");
        }
    }

    private void seed(String username, String email, String password, User.Role role) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setEnabled(true);
        userRepository.save(user);
        log.info("Seeded {} user: {}", role, username);
    }
}
