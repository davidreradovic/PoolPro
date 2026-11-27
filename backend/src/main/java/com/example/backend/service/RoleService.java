package com.example.backend.service;

import com.example.backend.repository.EmployeeRepository;
import com.example.backend.repository.SupervisorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoleService {

    public static final String SUPERVISOR = "SUPERVISOR";
    public static final String EMPLOYEE = "EMPLOYEE";
    public static final String CLIENT = "CLIENT";

    private final SupervisorRepository supervisorRepository;
    private final EmployeeRepository employeeRepository;

    public RoleService(SupervisorRepository supervisorRepository, EmployeeRepository employeeRepository) {
        this.supervisorRepository = supervisorRepository;
        this.employeeRepository = employeeRepository;
    }

    public String roleOf(Integer userId) {
        if (supervisorRepository.existsByUser_IdUser(userId)) {
            return SUPERVISOR;
        }
        if (employeeRepository.existsByUser_IdUser(userId)) {
            return EMPLOYEE;
        }
        return CLIENT;
    }
}