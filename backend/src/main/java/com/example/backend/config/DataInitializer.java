package com.example.backend.config;

import com.example.backend.entity.Supervisor;
import com.example.backend.entity.User;
import com.example.backend.repository.SupervisorRepository;
import com.example.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final int MIN_PASSWORD_LENGTH = 12;

    private final UserRepository userRepository;
    private final SupervisorRepository supervisorRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public DataInitializer(UserRepository userRepository,
                           SupervisorRepository supervisorRepository,
                           BCryptPasswordEncoder passwordEncoder,
                           @Value("${poolpro.admin.username:admin}") String adminUsername,
                           @Value("${poolpro.admin.password:}") String adminPassword) {
        this.userRepository = userRepository;
        this.supervisorRepository = supervisorRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (supervisorRepository.count() > 0) {
            return;
        }

        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("No supervisor exists and poolpro.admin.password is not set. "
                    + "Skipping creation of the initial supervisor.");
            return;
        }
        if (adminPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                    "poolpro.admin.password must be at least " + MIN_PASSWORD_LENGTH + " characters long");
        }
        if (userRepository.existsByUsername(adminUsername)) {
            log.warn("User '{}' already exists but is not a supervisor. Skipping initial supervisor creation.",
                    adminUsername);
            return;
        }

        User user = new User();
        user.setUsername(adminUsername);
        user.setFirstName("Glavni");
        user.setLastName("Supervisor");
        user.setEmail(adminUsername + "@poolpro.com");
        user.setPhone("065123456");
        user.setStatus(User.UserStatus.active);
        user.setPasswordHash(passwordEncoder.encode(adminPassword));
        User savedUser = userRepository.save(user);

        Supervisor supervisor = new Supervisor();
        supervisor.setUser(savedUser);
        supervisorRepository.save(supervisor);

        log.info("Initial supervisor '{}' created.", adminUsername);
    }
}