package com.example.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * Zaštita od CSRF-a uz kolačiće: svaki zahtjev koji mijenja podatke (POST, PUT, DELETE...)
 * s Origin zaglavljem koje nije na popisu dozvoljenih adresa se odbija.
 * Zahtjevi bez Origin zaglavlja dolaze iz alata (Postman, curl), a ne iz preglednika sa strane.
 */
@Component
public class CsrfOriginFilter extends OncePerRequestFilter {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final Set<String> allowedOrigins;
    private final RestSecurityErrorHandler errorHandler;

    public CsrfOriginFilter(@Value("${app.cors.allowed-origins}") List<String> allowedOrigins,
                            RestSecurityErrorHandler errorHandler) {
        this.allowedOrigins = Set.copyOf(allowedOrigins);
        this.errorHandler = errorHandler;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String origin = request.getHeader("Origin");

        if (origin != null
                && !SAFE_METHODS.contains(request.getMethod())
                && !allowedOrigins.contains(origin)) {
            errorHandler.handle(request, response, new AccessDeniedException("Origin not allowed"));
            return;
        }

        filterChain.doFilter(request, response);
    }
}