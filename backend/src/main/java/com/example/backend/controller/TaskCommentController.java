package com.example.backend.controller;

import com.example.backend.dto.CreateTaskCommentRequest;
import com.example.backend.dto.TaskCommentResponse;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.TaskCommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/task-comments")
public class TaskCommentController {

    private final TaskCommentService taskCommentService;
    private final CurrentUser currentUser;

    public TaskCommentController(TaskCommentService taskCommentService, CurrentUser currentUser) {
        this.taskCommentService = taskCommentService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE', 'SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskCommentResponse createComment(@Valid @RequestBody CreateTaskCommentRequest request) {
        return taskCommentService.create(request, currentUser.get());
    }

    @GetMapping("/task/{taskId}")
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE', 'SUPERVISOR')")
    public List<TaskCommentResponse> getCommentsByTask(@PathVariable Integer taskId) {
        return taskCommentService.getComments(taskId, currentUser.get());
    }
}