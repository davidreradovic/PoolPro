package com.example.backend.service;

import com.example.backend.dto.AuthResponse;
import com.example.backend.dto.ChangePasswordRequest;
import com.example.backend.dto.LoginRequest;
import com.example.backend.dto.RegisterRequest;
import com.example.backend.dto.UserResponse;
import com.example.backend.entity.Client;
import com.example.backend.entity.Employee;
import com.example.backend.entity.Supervisor;
import com.example.backend.entity.User;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.exception.UnauthorizedException;
import com.example.backend.mapper.UserMapper;
import com.example.backend.repository.ClientRepository;
import com.example.backend.repository.EmployeeRepository;
import com.example.backend.repository.SupervisorRepository;
import com.example.backend.repository.UserRepository;
import com.example.backend.security.JwtService;
import com.example.backend.security.LoginAttemptService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class AuthService {

    /** Tokeni idu samo u kolačiće (kontroler), a u JSON odgovor samo podaci o korisniku. */
    public record AuthResult(AuthResponse response, String accessToken, String refreshToken) {}

    private static final String DEFAULT_EMPLOYEE_DESCRIPTION = "Employee";

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final SupervisorRepository supervisorRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final RoleService roleService;
    private final LoginAttemptService loginAttemptService;
    private final UserMapper userMapper;

    // hash za provjeru lozinke kad korisnik ne postoji, da vrijeme odgovora ne otkriva postojanje računa
    private final String dummyHash;

    public AuthService(UserRepository userRepository,
                       ClientRepository clientRepository,
                       EmployeeRepository employeeRepository,
                       SupervisorRepository supervisorRepository,
                       BCryptPasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       RefreshTokenService refreshTokenService,
                       RoleService roleService,
                       LoginAttemptService loginAttemptService,
                       UserMapper userMapper) {
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.employeeRepository = employeeRepository;
        this.supervisorRepository = supervisorRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.roleService = roleService;
        this.loginAttemptService = loginAttemptService;
        this.userMapper = userMapper;
        this.dummyHash = passwordEncoder.encode("not-a-real-password");
    }

    @Transactional
    public UserResponse registerClient(RegisterRequest request) {
        User user = createUser(request);

        Client client = new Client();
        client.setUser(user);
        clientRepository.save(client);

        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse registerEmployee(RegisterRequest request) {
        User user = createUser(request);

        Employee employee = new Employee();
        employee.setUser(user);
        employee.setDescription(request.getDescription() == null || request.getDescription().isBlank()
                ? DEFAULT_EMPLOYEE_DESCRIPTION
                : request.getDescription().trim());
        employeeRepository.save(employee);

        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse registerSupervisor(RegisterRequest request) {
        User user = createUser(request);

        Supervisor supervisor = new Supervisor();
        supervisor.setUser(user);
        supervisorRepository.saveAndFlush(supervisor);

        return userMapper.toResponse(user);
    }

    @Transactional
    public AuthResult login(LoginRequest request, String clientIp) {
        String key = clientIp + "|" + request.getUsername().toLowerCase(Locale.ROOT);
        loginAttemptService.checkNotLocked(key);

        User user = userRepository.findByUsername(request.getUsername()).orElse(null);
        String hash = user == null ? dummyHash : user.getPasswordHash();
        boolean passwordMatches = passwordEncoder.matches(request.getPassword(), hash);

        if (user == null || !passwordMatches || user.getStatus() != User.UserStatus.active) {
            loginAttemptService.recordFailure(key);
            throw new UnauthorizedException("Invalid username or password");
        }

        loginAttemptService.recordSuccess(key);
        return session(user, refreshTokenService.issue(user), "Login successful");
    }

    // noRollbackFor: pri otkrivanju ponovne upotrebe tokena poništavanje svih tokena mora ostati u bazi
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResult refresh(String refreshToken) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(refreshToken);
        return session(rotation.user(), rotation.refreshToken(), "Token refreshed");
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    /** Podaci o prijavljenom korisniku (koristi se pri učitavanju stranice). */
    public AuthResponse me(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return profile(user, "OK");
    }

    /** Mijenja lozinku, poništava sve ranije tokene i izdaje novi par za ovu sesiju. */
    @Transactional
    public AuthResult changePassword(Integer userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Incorrect old password");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the old one");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(Instant.now());
        userRepository.save(user);

        refreshTokenService.revokeAllForUser(userId);
        return session(user, refreshTokenService.issue(user), "Password changed successfully");
    }

    // ---------- pomoćne metode ----------

    private User createUser(RegisterRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();

        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already exists");
        }

        User user = new User();
        user.setUsername(username);
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(email);
        user.setPhone(request.getPhone().trim());
        user.setStatus(User.UserStatus.active);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        return userRepository.save(user);
    }

    private AuthResult session(User user, String refreshToken, String message) {
        String role = roleService.roleOf(user.getIdUser());
        String accessToken = jwtService.generateToken(user.getIdUser(), user.getUsername(), role);
        return new AuthResult(profile(user, message, role), accessToken, refreshToken);
    }

    private AuthResponse profile(User user, String message) {
        return profile(user, message, roleService.roleOf(user.getIdUser()));
    }

    private AuthResponse profile(User user, String message, String role) {
        return new AuthResponse(
                user.getIdUser(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                role,
                message
        );
    }
}