package com.example.backend.controller;

import com.example.backend.dto.CreateTaskRequest;
import com.example.backend.dto.PageResponse;
import com.example.backend.dto.TaskResponse;
import com.example.backend.entity.Task;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;
    private final CurrentUser currentUser;

    public TaskController(TaskService taskService, CurrentUser currentUser) {
        this.taskService = taskService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(@Valid @RequestBody CreateTaskRequest request) {
        return taskService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    public PageResponse<TaskResponse> getAllTasks(
            @RequestParam(required = false) Task.TaskStatus status,
            @PageableDefault(size = 20, sort = "idTask", direction = Sort.Direction.DESC) Pageable pageable) {
        return taskService.getAll(status, pageable);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public PageResponse<TaskResponse> getMyTasks(
            @PageableDefault(size = 20, sort = "idTask", direction = Sort.Direction.DESC) Pageable pageable) {
        return taskService.getByEmployee(currentUser.id(), pageable);
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public PageResponse<TaskResponse> getTasksByEmployee(
            @PathVariable Integer employeeId,
            @PageableDefault(size = 20, sort = "idTask", direction = Sort.Direction.DESC) Pageable pageable) {
        return taskService.getByEmployee(employeeId, pageable);
    }

    @GetMapping("/project/{projectId}")
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE', 'SUPERVISOR')")
    public List<TaskResponse> getTasksByProject(@PathVariable Integer projectId) {
        return taskService.getByProject(projectId, currentUser.get());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE', 'SUPERVISOR')")
    public TaskResponse getTaskById(@PathVariable Integer id) {
        return taskService.getTask(id, currentUser.get());
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'SUPERVISOR')")
    public TaskResponse updateTaskStatus(@PathVariable Integer id,
                                         @RequestParam Task.TaskStatus status) {
        return taskService.updateStatus(id, status, currentUser.get());
    }

    @PutMapping("/{taskId}/assign/{employeeId}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public TaskResponse assignTaskToEmployee(@PathVariable Integer taskId,
                                             @PathVariable Integer employeeId) {
        return taskService.assign(taskId, employeeId);
    }

    @PutMapping("/{taskId}/unassign")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public TaskResponse unassignTaskFromEmployee(@PathVariable Integer taskId) {
        return taskService.unassign(taskId);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Integer id) {
        taskService.delete(id);
    }
}