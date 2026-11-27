package com.example.backend.service;

import com.example.backend.entity.Project;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.repository.ProjectRepository;
import com.example.backend.repository.TaskRepository;
import com.example.backend.security.AuthenticatedUser;
import org.springframework.stereotype.Component;

@Component
public class ProjectAccessPolicy {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;

    public ProjectAccessPolicy(TaskRepository taskRepository, ProjectRepository projectRepository) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
    }

    public boolean isSupervisor(AuthenticatedUser actor) {
        return RoleService.SUPERVISOR.equals(actor.role());
    }

    public boolean isOwner(AuthenticatedUser actor, Project project) {
        return RoleService.CLIENT.equals(actor.role())
                && project.getClient() != null
                && project.getClient().getIdClient().equals(actor.id());
    }

    public boolean canView(AuthenticatedUser actor, Project project) {
        if (isSupervisor(actor) || isOwner(actor, project)) {
            return true;
        }
        return RoleService.EMPLOYEE.equals(actor.role())
                && taskRepository.existsByProject_IdProjectAndEmployee_IdEmployee(
                project.getIdProject(), actor.id());
    }

    /** Vraća projekat ili baca 404 (i kad ne postoji, i kad ga korisnik ne smije vidjeti). */
    public Project requireViewable(Integer projectId, AuthenticatedUser actor) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));
        if (!canView(actor, project)) {
            throw new ResourceNotFoundException("Project", projectId);
        }
        return project;
    }
}