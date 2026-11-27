package com.example.backend.controller;

import com.example.backend.dto.AuthResponse;
import com.example.backend.dto.ChangePasswordRequest;
import com.example.backend.dto.LoginRequest;
import com.example.backend.dto.RegisterRequest;
import com.example.backend.dto.UserResponse;
import com.example.backend.exception.ApiError;
import com.example.backend.exception.UnauthorizedException;
import com.example.backend.security.AuthCookies;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.AuthService;
import com.example.backend.service.AuthService.AuthResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUser currentUser;
    private final AuthCookies authCookies;

    public AuthController(AuthService authService, CurrentUser currentUser, AuthCookies authCookies) {
        this.authService = authService;
        this.currentUser = currentUser;
        this.authCookies = authCookies;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerClient(@Valid @RequestBody RegisterRequest request) {
        return authService.registerClient(request);
    }

    @PostMapping("/register-employee")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerEmployee(@Valid @RequestBody RegisterRequest request) {
        return authService.registerEmployee(request);
    }

    @PostMapping("/register-supervisor")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerSupervisor(@Valid @RequestBody RegisterRequest request) {
        return authService.registerSupervisor(request);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletRequest httpRequest) {
        return withSession(authService.login(request, httpRequest.getRemoteAddr()));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public AuthResponse me() {
        return authService.me(currentUser.id());
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            @CookieValue(name = AuthCookies.REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletRequest httpRequest) {

        if (refreshToken == null || refreshToken.isBlank()) {
            return unauthorizedAndClearCookies(httpRequest, "Missing refresh token");
        }

        try {
            return withSession(authService.refresh(refreshToken));
        } catch (UnauthorizedException ex) {
            return unauthorizedAndClearCookies(httpRequest, ex.getMessage());
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = AuthCookies.REFRESH_COOKIE, required = false) String refreshToken) {

        if (refreshToken != null && !refreshToken.isBlank()) {
            authService.logout(refreshToken);
        }

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, authCookies.clearAccess().toString())
                .header(HttpHeaders.SET_COOKIE, authCookies.clearRefresh().toString())
                .build();
    }

    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AuthResponse> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        return withSession(authService.changePassword(currentUser.id(), request));
    }

    // ---------- pomoćne metode ----------

    private ResponseEntity<AuthResponse> withSession(AuthResult result) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, authCookies.access(result.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, authCookies.refresh(result.refreshToken()).toString())
                .body(result.response());
    }

    private ResponseEntity<ApiError> unauthorizedAndClearCookies(HttpServletRequest request, String message) {
        ApiError body = new ApiError(Instant.now(), 401, "Unauthorized", message, request.getRequestURI(), null);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.SET_COOKIE, authCookies.clearAccess().toString())
                .header(HttpHeaders.SET_COOKIE, authCookies.clearRefresh().toString())
                .body(body);
    }
}