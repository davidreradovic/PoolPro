package com.example.backend.controller;

import com.example.backend.dto.EmployeeResponse;
import com.example.backend.entity.Employee;
import com.example.backend.entity.User;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.EmployeeMapper;
import com.example.backend.repository.EmployeeRepository;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.UserAccountService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@PreAuthorize("hasRole('SUPERVISOR')")
public class EmployeeController {

    private static final int MAX_DESCRIPTION = 45;

    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    private final UserAccountService userAccountService;
    private final CurrentUser currentUser;

    public EmployeeController(EmployeeRepository employeeRepository,
                              EmployeeMapper employeeMapper,
                              UserAccountService userAccountService,
                              CurrentUser currentUser) {
        this.employeeRepository = employeeRepository;
        this.employeeMapper = employeeMapper;
        this.userAccountService = userAccountService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<EmployeeResponse> getAllEmployees() {
        return employeeMapper.toResponseList(employeeRepository.findAll());
    }

    @GetMapping("/{id}")
    public EmployeeResponse getEmployeeById(@PathVariable Integer id) {
        return employeeMapper.toResponse(find(id));
    }

    // zaposleni smije samo svoj profil, supervizor bilo čiji
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('SUPERVISOR') or (hasRole('EMPLOYEE') and @currentUser.id() == #userId)")
    public EmployeeResponse getEmployeeByUserId(@PathVariable Integer userId) {
        Employee employee = employeeRepository.findByUser_IdUser(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", userId));
        return employeeMapper.toResponse(employee);
    }

    @PutMapping("/{id}/description")
    public EmployeeResponse updateDescription(@PathVariable Integer id,
                                              @RequestParam String description) {
        String value = description == null ? "" : description.trim();
        if (value.isEmpty() || value.length() > MAX_DESCRIPTION) {
            throw new BadRequestException("Description must be 1-" + MAX_DESCRIPTION + " characters");
        }
        Employee employee = find(id);
        employee.setDescription(value);
        return employeeMapper.toResponse(employeeRepository.save(employee));
    }

    @PutMapping("/{id}/status")
    public EmployeeResponse updateEmployeeUserStatus(@PathVariable Integer id,
                                                     @RequestParam User.UserStatus status) {
        Employee employee = find(id);
        // changeStatus ponistava refresh tokene pri deaktivaciji
        userAccountService.changeStatus(employee.getUser().getIdUser(), status, currentUser.id());
        return employeeMapper.toResponse(find(id));
    }

    private Employee find(Integer id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }
}