package com.example.backend.service;

import org.junit.jupiter.api.Test;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;
import com.example.backend.security.JwtService;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef0123".getBytes());
    private static final String OTHER_SECRET = Base64.getEncoder()
            .encodeToString("fedcba9876543210fedcba9876543210fedc".getBytes());

    @Test
    void token_carriesUserIdUsernameAndRole() {
        JwtService service = new JwtService(SECRET, 60_000);

        String token = service.generateToken(7, "anna", "CLIENT");

        assertTrue(service.isTokenValid(token));
        assertEquals(7, service.extractUserId(token));
        assertEquals("anna", service.extractUsername(token));
        assertEquals("CLIENT", service.extractRole(token));
    }

    @Test
    void shortSecret_isRejected() {
        String shortSecret = Base64.getEncoder().encodeToString(new byte[16]);

        assertThrows(IllegalStateException.class, () -> new JwtService(shortSecret, 60_000));
    }

    @Test
    void secretThatIsNotBase64_isRejected() {
        assertThrows(IllegalStateException.class, () -> new JwtService("not base64 !!", 60_000));
    }

    @Test
    void expiredToken_isInvalid() {
        JwtService service = new JwtService(SECRET, -1000);

        assertFalse(service.isTokenValid(service.generateToken(1, "anna", "CLIENT")));
    }

    @Test
    void tamperedToken_isInvalid() {
        JwtService service = new JwtService(SECRET, 60_000);
        String[] parts = service.generateToken(1, "anna", "CLIENT").split("\\.");

        String tampered = parts[0] + "." + "X" + parts[1].substring(1) + "." + parts[2];

        assertFalse(service.isTokenValid(tampered));
    }

    @Test
    void tokenSignedWithAnotherSecret_isInvalid() {
        String token = new JwtService(OTHER_SECRET, 60_000).generateToken(1, "anna", "CLIENT");

        assertFalse(new JwtService(SECRET, 60_000).isTokenValid(token));
    }
}
