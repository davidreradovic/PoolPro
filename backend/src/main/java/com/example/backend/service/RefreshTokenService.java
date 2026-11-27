package com.example.backend.service;

import com.example.backend.entity.RefreshToken;
import com.example.backend.entity.User;
import com.example.backend.exception.UnauthorizedException;
import com.example.backend.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    private static final int TOKEN_BYTES = 32;
    private static final String INVALID_TOKEN = "Invalid refresh token";

    public record Rotation(User user, String refreshToken) {}

    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Duration lifetime;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               @Value("${jwt.refresh-expiration-days:7}") long lifetimeDays) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.lifetime = Duration.ofDays(lifetimeDays);
    }

    /** Izdaje novi refresh token; vraća sirovu vrijednost (u bazi se čuva samo hash). */
    @Transactional
    public String issue(User user) {
        return createToken(user, Instant.now());
    }

    /**
     * Mijenja iskorišteni token novim parom. noRollbackFor je namjeran: kad se otkrije ponovna upotreba
     * starog tokena, poništavanje svih tokena mora ostati u bazi i uz bačen izuzetak.
     */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public Rotation rotate(String rawToken) {
        Instant now = Instant.now();

        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new UnauthorizedException(INVALID_TOKEN));
        User user = stored.getUser();

        if (stored.getRevokedAt() != null) {
            // token je već iskorišten: moguća krađa, poništi sve tokene korisnika
            refreshTokenRepository.revokeAllForUser(user.getIdUser(), now);
            throw new UnauthorizedException(INVALID_TOKEN);
        }
        if (stored.getExpiresAt().isBefore(now) || user.getStatus() != User.UserStatus.active) {
            throw new UnauthorizedException(INVALID_TOKEN);
        }

        stored.setRevokedAt(now);
        return new Rotation(user, createToken(user, now));
    }

    @Transactional
    public void revoke(String rawToken) {
        refreshTokenRepository.findByTokenHash(hash(rawToken)).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(Instant.now());
            }
        });
    }

    @Transactional
    public void revokeAllForUser(Integer userId) {
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void deleteExpiredTokens() {
        refreshTokenRepository.deleteExpiredBefore(Instant.now().minus(Duration.ofDays(1)));
    }

    // ---------- pomoćne metode ----------

    private String createToken(User user, Instant now) {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hash(rawToken));
        token.setCreatedAt(now);
        token.setExpiresAt(now.plus(lifetime));
        refreshTokenRepository.save(token);

        return rawToken;
    }

    private static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}