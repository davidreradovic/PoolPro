package com.example.backend.security;

import com.example.backend.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final int CLEANUP_THRESHOLD = 10_000;

    private static final class Attempt {
        int failures;
        Instant windowEnd;
        Instant lockedUntil;
    }

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public void checkNotLocked(String key) {
        Attempt attempt = attempts.get(key);
        if (attempt != null && attempt.lockedUntil != null && Instant.now().isBefore(attempt.lockedUntil)) {
            throw new TooManyRequestsException("Too many failed login attempts. Try again later.");
        }
    }

    public void recordFailure(String key) {
        Instant now = Instant.now();

        attempts.compute(key, (k, existing) -> {
            Attempt attempt = existing;
            boolean expired = attempt == null
                    || (now.isAfter(attempt.windowEnd)
                    && (attempt.lockedUntil == null || now.isAfter(attempt.lockedUntil)));
            if (expired) {
                attempt = new Attempt();
                attempt.windowEnd = now.plus(WINDOW);
            }
            attempt.failures++;
            if (attempt.failures >= MAX_ATTEMPTS) {
                attempt.lockedUntil = now.plus(LOCK_DURATION);
                if (attempt.lockedUntil.isAfter(attempt.windowEnd)) {
                    attempt.windowEnd = attempt.lockedUntil;
                }
            }
            return attempt;
        });

        if (attempts.size() > CLEANUP_THRESHOLD) {
            attempts.values().removeIf(a -> now.isAfter(a.windowEnd)
                    && (a.lockedUntil == null || now.isAfter(a.lockedUntil)));
        }
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }
}