package com.example.backend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AuthCookies {

    public static final String ACCESS_COOKIE = "poolpro_access";
    public static final String REFRESH_COOKIE = "poolpro_refresh";

    private static final String ACCESS_PATH = "/api";
    private static final String REFRESH_PATH = "/api/auth";

    private final boolean secure;
    private final Duration accessMaxAge;
    private final Duration refreshMaxAge;

    public AuthCookies(@Value("${app.cookie.secure:true}") boolean secure,
                       @Value("${jwt.expiration}") long accessExpirationMs,
                       @Value("${jwt.refresh-expiration-days:7}") long refreshDays) {
        this.secure = secure;
        this.accessMaxAge = Duration.ofMillis(accessExpirationMs);
        this.refreshMaxAge = Duration.ofDays(refreshDays);
    }

    public ResponseCookie access(String token) {
        return build(ACCESS_COOKIE, token, ACCESS_PATH, accessMaxAge);
    }

    public ResponseCookie refresh(String token) {
        return build(REFRESH_COOKIE, token, REFRESH_PATH, refreshMaxAge);
    }

    public ResponseCookie clearAccess() {
        return build(ACCESS_COOKIE, "", ACCESS_PATH, Duration.ZERO);
    }

    public ResponseCookie clearRefresh() {
        return build(REFRESH_COOKIE, "", REFRESH_PATH, Duration.ZERO);
    }

    private ResponseCookie build(String name, String value, String path, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(path)
                .maxAge(maxAge)
                .build();
    }
}