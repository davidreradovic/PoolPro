package com.example.backend.controller;

import com.example.backend.dto.CreateProjectCommentRequest;
import com.example.backend.dto.ProjectCommentResponse;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.ProjectCommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/project-comments")
public class ProjectCommentController {

    private final ProjectCommentService projectCommentService;
    private final CurrentUser currentUser;

    public ProjectCommentController(ProjectCommentService projectCommentService, CurrentUser currentUser) {
        this.projectCommentService = projectCommentService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE', 'SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectCommentResponse createComment(@Valid @RequestBody CreateProjectCommentRequest request) {
        return projectCommentService.create(request, currentUser.get());
    }

    @GetMapping("/project/{projectId}")
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE', 'SUPERVISOR')")
    public List<ProjectCommentResponse> getCommentsByProject(@PathVariable Integer projectId) {
        return projectCommentService.getComments(projectId, currentUser.get());
    }
}