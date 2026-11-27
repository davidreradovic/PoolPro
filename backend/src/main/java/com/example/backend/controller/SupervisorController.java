package com.example.backend.controller;

import com.example.backend.entity.Supervisor;
import com.example.backend.repository.SupervisorRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.example.backend.dto.SupervisorResponse;
import com.example.backend.mapper.SupervisorMapper;

@RestController
@RequestMapping("/api/supervisors")
//@CrossOrigin(origins = "*")
public class SupervisorController {

    private final SupervisorRepository supervisorRepository;
    private final SupervisorMapper supervisorMapper;

    public SupervisorController(SupervisorRepository supervisorRepository, SupervisorMapper supervisorMapper) {
        this.supervisorRepository = supervisorRepository;
        this.supervisorMapper = supervisorMapper;
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    public List<SupervisorResponse> getAllSupervisors() {
        return supervisorMapper.toResponseList(supervisorRepository.findAll());
    }
}