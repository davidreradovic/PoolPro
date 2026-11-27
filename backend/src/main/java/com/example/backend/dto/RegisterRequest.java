package com.example.backend.dto;
import jakarta.validation.constraints.*;

public class RegisterRequest {
    @NotBlank(message = "Username is required")
    @Size(max = 45, message = "Username must be at most 45 characters")
    private String username;
    @NotBlank(message = "First name is required")
    @Size(max = 45, message = "First name must be at most 45 characters")
    private String firstName;
    @NotBlank(message = "Last name is required")
    @Size(max = 45, message = "Last name must be at most 45 characters")
    private String lastName;
    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
    private String password;
    @NotBlank(message = "Email is required")
    @Email(message = "Email is not valid")
    @Size(max = 100, message = "Email must be at most 100 characters")
    private String email;
    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^\\+?[0-9 ()/-]{6,45}$", message = "Phone number is not valid")
    private String phone;
    private String role; // CLIENT, EMPLOYEE, SUPERVISOR
    private String status; // active, inactive
    private String description; // za EMPLOYEE

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
