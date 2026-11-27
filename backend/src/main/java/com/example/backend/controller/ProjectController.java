package com.example.backend.controller;

import com.example.backend.dto.*;
import com.example.backend.entity.Project;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final CurrentUser currentUser;

    public ProjectController(ProjectService projectService, CurrentUser currentUser) {
        this.projectService = projectService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse createProject(@Valid @RequestBody CreateProjectRequest request) {
        return projectService.create(currentUser.id(), request);
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    public PageResponse<ProjectResponse> getAllProjects(
            @RequestParam(required = false) Project.ProjectStatus status,
            @PageableDefault(size = 20, sort = "idProject", direction = Sort.Direction.DESC) Pageable pageable) {
        return projectService.getAll(status, pageable);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    public PageResponse<ProjectResponse> getMyProjects(
            @PageableDefault(size = 20, sort = "idProject", direction = Sort.Direction.DESC) Pageable pageable) {
        return projectService.getByClient(currentUser.id(), pageable);
    }

    @GetMapping("/client/{clientId}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public PageResponse<ProjectResponse> getProjectsByClient(
            @PathVariable Integer clientId,
            @PageableDefault(size = 20, sort = "idProject", direction = Sort.Direction.DESC) Pageable pageable) {
        return projectService.getByClient(clientId, pageable);
    }

    @GetMapping("/public-showcase")
    public List<PublicProjectResponse> getPublicProjectShowcase() {
        return projectService.getPublicShowcase();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE', 'SUPERVISOR')")
    public ProjectResponse getProjectById(@PathVariable Integer id) {
        return projectService.getProject(id, currentUser.get());
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ProjectResponse updateProjectStatus(@PathVariable Integer id,
                                               @RequestParam Project.ProjectStatus status) {
        return projectService.updateStatus(id, status);
    }

    @PutMapping("/{id}/public")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ProjectResponse updateProjectVisibility(@PathVariable Integer id,
                                                   @RequestParam boolean publicProject) {
        return projectService.updateVisibility(id, publicProject);
    }

    @GetMapping("/{id}/tasks")
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE', 'SUPERVISOR')")
    public List<ProjectTaskResponse> getProjectTasks(@PathVariable Integer id) {
        return projectService.getProjectTasks(id, currentUser.get());
    }

    @PostMapping("/{id}/complaints")
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectComplaintResponse createProjectComplaint(@PathVariable Integer id,
                                                           @Valid @RequestBody CreateComplaintRequest request) {
        return projectService.createComplaint(id, request, currentUser.get());
    }

    @GetMapping("/{id}/complaints")
    @PreAuthorize("hasAnyRole('CLIENT', 'SUPERVISOR')")
    public List<ProjectComplaintResponse> getProjectComplaints(@PathVariable Integer id) {
        return projectService.getComplaints(id, currentUser.get());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProject(@PathVariable Integer id) {
        projectService.delete(id);
    }
}