package com.example.backend.controller;

import com.example.backend.dto.ClientResponse;
import com.example.backend.dto.ContactResponse;
import com.example.backend.dto.UserResponse;
import com.example.backend.entity.Client;
import com.example.backend.entity.User;
import com.example.backend.repository.ClientRepository;
import com.example.backend.repository.EmployeeRepository;
import com.example.backend.repository.SupervisorRepository;
import com.example.backend.repository.UserRepository;
import com.example.backend.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.example.backend.service.MessageService;
import java.security.Principal;
import java.util.List;
import java.util.stream.Collectors;
import com.example.backend.security.CurrentUser;

@RestController
@RequestMapping("/api/users")
//@CrossOrigin(origins = "http://localhost:4200")
public class UserController {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final SupervisorRepository supervisorRepository;
    private final MessageService messageService;
    private final CurrentUser currentUser;

    public UserController(
            UserRepository userRepository,
            ClientRepository clientRepository,
            EmployeeRepository employeeRepository,
            SupervisorRepository supervisorRepository,
            MessageService messageService,
            CurrentUser currentUser
    ) {
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.employeeRepository = employeeRepository;
        this.supervisorRepository = supervisorRepository;
        this.messageService=messageService;
        this.currentUser=currentUser;
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::toUserResponse)
                .toList();
    }

    @GetMapping("/clients")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public List<ClientResponse> getClients() {
        return clientRepository.findAll()
                .stream()
                .filter(client -> client.getUser() != null && client.getUser().getStatus() == User.UserStatus.active)
                .map(client -> {
                    User user = client.getUser();
                    ClientResponse dto = new ClientResponse();
                    dto.setIdClient(client.getIdClient());
                    dto.setFirstName(user.getFirstName());
                    dto.setLastName(user.getLastName());
                    dto.setUsername(user.getUsername());
                    dto.setEmail(user.getEmail());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<String> activateUser(@PathVariable Integer id) {
        return updateUserStatus(id, User.UserStatus.active);
    }

    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<String> deactivateUser(@PathVariable Integer id, Principal principal) {
        User currentUser = userRepository.findByUsername(principal.getName()).orElse(null);
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Current user not found");
        }

        if (currentUser.getIdUser().equals(id)) {
            return ResponseEntity.badRequest().body("Supervisor cannot deactivate their own account");
        }

        return updateUserStatus(id, User.UserStatus.inactive);
    }

    @GetMapping("/message-recipients")
    @PreAuthorize("isAuthenticated()")
    public List<ContactResponse> getMessageRecipients(Principal principal) {
        String currentUsername = principal.getName();
        User currentUser = userRepository.findByUsername(currentUsername).orElse(null);

        if (currentUser == null) {
            return List.of();
        }

        return userRepository.findAll()
                .stream()
                .filter(u -> !u.getIdUser().equals(currentUser.getIdUser()))
                .filter(u -> u.getStatus() == User.UserStatus.active)
                .filter(u -> canSendMessage(currentUser, u))
                .map(this::toContactResponse)
                .collect(Collectors.toList());
    }

    @GetMapping("/message-recipients/search")
    @PreAuthorize("isAuthenticated()")
    public List<ContactResponse> searchMessageRecipients(
            @RequestParam String username,
            Principal principal
    ) {
        String query = username == null ? "" : username.trim();
        if (query.length() < 2) {
            return List.of();
        }

        User currentUser = userRepository.findByUsername(principal.getName()).orElse(null);
        if (currentUser == null) {
            return List.of();
        }

        return userRepository.findTop10ByUsernameContainingIgnoreCaseAndStatus(query, User.UserStatus.active)
                .stream()
                .filter(u -> !u.getIdUser().equals(currentUser.getIdUser()))
                .filter(u -> canSendMessage(currentUser, u))
                .map(this::toContactResponse)
                .collect(Collectors.toList());
    }

    private ResponseEntity<String> updateUserStatus(Integer id, User.UserStatus status) {
        String action = status == User.UserStatus.active ? "activated" : "deactivated";
        return userRepository.findById(id)
                .map(user -> {
                    if (user.getStatus() == status) {
                        return ResponseEntity.ok("User account is already " + status.name());
                    }
                    user.setStatus(status);
                    userRepository.save(user);
                    return ResponseEntity.ok("User account " + action + " successfully");
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found"));
    }

    private UserResponse toUserResponse(User user) {
        UserResponse dto = new UserResponse();
        dto.setIdUser(user.getIdUser());
        dto.setUsername(user.getUsername());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setStatus(user.getStatus());
        return dto;
    }

    private ContactResponse toContactResponse(User user) {
        ContactResponse dto = new ContactResponse();
        dto.setIdUser(user.getIdUser());
        dto.setUsername(user.getUsername());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setEmail(user.getEmail());
        dto.setRole(getRole(user));
        return dto;
    }

    private boolean canSendMessage(User sender, User receiver) {
        if (supervisorRepository.existsByUser_IdUser(sender.getIdUser())) {
            return true;
        }

        boolean senderIsEmployee = employeeRepository.existsByUser_IdUser(sender.getIdUser());
        boolean senderIsClient = clientRepository.existsByUser_IdUser(sender.getIdUser());
        return (senderIsEmployee || senderIsClient)
                && supervisorRepository.existsByUser_IdUser(receiver.getIdUser());
    }

    private String getRole(User user) {
        if (supervisorRepository.existsByUser_IdUser(user.getIdUser())) {
            return "SUPERVISOR";
        }
        if (employeeRepository.existsByUser_IdUser(user.getIdUser())) {
            return "EMPLOYEE";
        }
        return "CLIENT";
    }


}