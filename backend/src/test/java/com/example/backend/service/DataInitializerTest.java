package com.example.backend.service;
import com.example.backend.repository.*;
import com.example.backend.entity.User;
import com.example.backend.config.DataInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;


@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestData.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:initializertest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class DataInitializerTest {

    @Autowired UserRepository userRepository;
    @Autowired SupervisorRepository supervisorRepository;
    @Autowired TestData data;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void run_withoutConfiguredPassword_createsNothing() {
        initializer("").run();

        assertEquals(0, supervisorRepository.count());
        assertTrue(userRepository.findByUsername("boss").isEmpty());
    }

    @Test
    void run_withWeakPassword_failsStartup() {
        assertThrows(IllegalStateException.class, () -> initializer("short").run());
    }

    @Test
    void run_withStrongPassword_createsSupervisorWithHashedPassword() {
        initializer("a-long-enough-password").run();

        User user = userRepository.findByUsername("boss").orElseThrow();
        assertEquals(1, supervisorRepository.count());
        assertNotEquals("a-long-enough-password", user.getPasswordHash());
        assertTrue(encoder.matches("a-long-enough-password", user.getPasswordHash()));
    }

    @Test
    void run_whenSupervisorAlreadyExists_doesNothing() {
        data.newSupervisor("existing");

        initializer("a-long-enough-password").run();

        assertTrue(userRepository.findByUsername("boss").isEmpty());
    }

    private DataInitializer initializer(String password) {
        return new DataInitializer(userRepository, supervisorRepository, encoder, "boss", password);
    }
}
