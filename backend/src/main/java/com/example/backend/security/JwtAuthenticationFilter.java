package com.example.backend.security;

import com.example.backend.entity.User;
import com.example.backend.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String token = readAccessCookie(request);

        if (token != null) {
            Optional<JwtService.TokenClaims> claims = jwtService.readToken(token);

            if (claims.isPresent() && isSessionValid(claims.get())) {
                AuthenticatedUser principal = new AuthenticatedUser(
                        claims.get().userId(), claims.get().username(), claims.get().role());

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                principal,
                                null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + claims.get().role()))
                        );

                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }

    private String readAccessCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (AuthCookies.ACCESS_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    /** Račun mora biti aktivan, a token ne smije biti izdat prije zadnje promjene lozinke. */
    private boolean isSessionValid(JwtService.TokenClaims claims) {
        return userRepository.findById(claims.userId())
                .filter(user -> user.getStatus() == User.UserStatus.active)
                .filter(user -> user.getUsername().equals(claims.username()))
                .filter(user -> user.getPasswordChangedAt() == null
                        || !claims.issuedAt().isBefore(user.getPasswordChangedAt().truncatedTo(ChronoUnit.SECONDS)))
                .isPresent();
    }
}