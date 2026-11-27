package com.example.backend.service;

import com.example.backend.entity.Task;
import com.example.backend.exception.ForbiddenException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.repository.TaskRepository;
import com.example.backend.security.AuthenticatedUser;
import org.springframework.stereotype.Component;

@Component
public class TaskAccessPolicy {

    private final ProjectAccessPolicy projectAccessPolicy;
    private final TaskRepository taskRepository;

    public TaskAccessPolicy(ProjectAccessPolicy projectAccessPolicy, TaskRepository taskRepository) {
        this.projectAccessPolicy = projectAccessPolicy;
        this.taskRepository = taskRepository;
    }

    /** Task vidi ko vidi njegov projekat. */
    public boolean canView(AuthenticatedUser actor, Task task) {
        return projectAccessPolicy.canView(actor, task.getProject());
    }

    public boolean isAssignedEmployee(AuthenticatedUser actor, Task task) {
        return RoleService.EMPLOYEE.equals(actor.role())
                && task.getEmployee() != null
                && task.getEmployee().getIdEmployee().equals(actor.id());
    }

    public boolean canChangeStatus(AuthenticatedUser actor, Task task) {
        return projectAccessPolicy.isSupervisor(actor) || isAssignedEmployee(actor, task);
    }

    /** Dodavanje slika: supervizor, dodijeljeni zaposleni ili klijent projekta. */
    public boolean canAttach(AuthenticatedUser actor, Task task) {
        return projectAccessPolicy.isSupervisor(actor)
                || isAssignedEmployee(actor, task)
                || projectAccessPolicy.isOwner(actor, task.getProject());
    }

    /** Vraća task ili baca 404 (i kad ne postoji, i kad ga korisnik ne smije vidjeti). */
    public Task requireViewable(Integer taskId, AuthenticatedUser actor) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", taskId));
        if (!canView(actor, task)) {
            throw new ResourceNotFoundException("Task", taskId);
        }
        return task;
    }

    public Task requireAttachable(Integer taskId, AuthenticatedUser actor) {
        Task task = requireViewable(taskId, actor);
        if (!canAttach(actor, task)) {
            throw new ForbiddenException("You cannot add content to this task");
        }
        return task;
    }
}