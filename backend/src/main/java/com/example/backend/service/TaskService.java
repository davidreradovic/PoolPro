package com.example.backend.service;

import com.example.backend.dto.CreateTaskRequest;
import com.example.backend.dto.PageResponse;
import com.example.backend.dto.TaskResponse;
import com.example.backend.entity.Employee;
import com.example.backend.entity.Project;
import com.example.backend.entity.Task;
import com.example.backend.entity.User;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ForbiddenException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.TaskMapper;
import com.example.backend.repository.EmployeeRepository;
import com.example.backend.repository.ProjectRepository;
import com.example.backend.repository.TaskRepository;
import com.example.backend.security.AuthenticatedUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class TaskService {

    private static final List<String> SORTABLE_FIELDS = List.of("idTask", "title", "status", "deadline");

    private static final Set<Task.TaskStatus> EMPLOYEE_ALLOWED_STATUSES =
            EnumSet.of(Task.TaskStatus.todo, Task.TaskStatus.in_progress, Task.TaskStatus.done);

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final EmployeeRepository employeeRepository;
    private final ProjectAccessPolicy projectAccessPolicy;
    private final TaskAccessPolicy taskAccessPolicy;
    private final TaskMapper taskMapper;

    public TaskService(TaskRepository taskRepository,
                       ProjectRepository projectRepository,
                       EmployeeRepository employeeRepository,
                       ProjectAccessPolicy projectAccessPolicy,
                       TaskAccessPolicy taskAccessPolicy,
                       TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.employeeRepository = employeeRepository;
        this.projectAccessPolicy = projectAccessPolicy;
        this.taskAccessPolicy = taskAccessPolicy;
        this.taskMapper = taskMapper;
    }

    // ---------- čitanje ----------

    public PageResponse<TaskResponse> getAll(Task.TaskStatus status, Pageable pageable) {
        SortValidator.requireSortableBy(pageable, SORTABLE_FIELDS);
        Page<Task> page = status == null
                ? taskRepository.findAll(pageable)
                : taskRepository.findByStatus(status, pageable);
        return PageResponse.of(page, taskMapper.toResponseList(page.getContent()));
    }

    public PageResponse<TaskResponse> getByEmployee(Integer employeeId, Pageable pageable) {
        SortValidator.requireSortableBy(pageable, SORTABLE_FIELDS);
        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException("Employee", employeeId);
        }
        Page<Task> page = taskRepository.findByEmployee_IdEmployee(employeeId, pageable);
        return PageResponse.of(page, taskMapper.toResponseList(page.getContent()));
    }

    public List<TaskResponse> getByProject(Integer projectId, AuthenticatedUser actor) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));
        if (!projectAccessPolicy.canView(actor, project)) {
            throw new ResourceNotFoundException("Project", projectId);
        }
        return taskMapper.toResponseList(taskRepository.findByProject_IdProject(projectId));
    }

    public TaskResponse getTask(Integer id, AuthenticatedUser actor) {
        Task task = findTask(id);
        if (!taskAccessPolicy.canView(actor, task)) {
            throw new ResourceNotFoundException("Task", id);
        }
        return taskMapper.toResponse(task);
    }

    // ---------- izmjene ----------

    @Transactional
    public TaskResponse create(CreateTaskRequest request) {
        Project project = projectRepository.findById(request.getIdProject())
                .orElseThrow(() -> new ResourceNotFoundException("Project", request.getIdProject()));

        Employee employee = request.getIdEmployee() == null
                ? null
                : findActiveEmployee(request.getIdEmployee());

        Task task = new Task();
        task.setProject(project);
        task.setEmployee(employee);
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setDeadline(request.getDeadline());

        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse updateStatus(Integer id, Task.TaskStatus status, AuthenticatedUser actor) {
        Task task = findTask(id);

        if (!taskAccessPolicy.canView(actor, task)) {
            throw new ResourceNotFoundException("Task", id);
        }
        if (!taskAccessPolicy.canChangeStatus(actor, task)) {
            throw new ForbiddenException("You are not assigned to this task");
        }
        if (!projectAccessPolicy.isSupervisor(actor) && !EMPLOYEE_ALLOWED_STATUSES.contains(status)) {
            throw new ForbiddenException("Only supervisors can set the status " + status);
        }

        task.setStatus(status);
        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse assign(Integer taskId, Integer employeeId) {
        Task task = findTask(taskId);
        requireReassignable(task);
        Employee employee = findActiveEmployee(employeeId);

        task.setEmployee(employee);
        if (task.getStatus() == Task.TaskStatus.todo) {
            task.setStatus(Task.TaskStatus.in_progress);
        }
        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse unassign(Integer taskId) {
        Task task = findTask(taskId);
        requireReassignable(task);

        task.setEmployee(null);
        task.setStatus(Task.TaskStatus.todo);
        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Transactional
    public void delete(Integer id) {
        Task task = findTask(id);
        try {
            taskRepository.delete(task);
            taskRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Task cannot be deleted because it has photos or comments");
        }
    }

    // ---------- pomoćne metode ----------

    private Task findTask(Integer id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    private Employee findActiveEmployee(Integer employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", employeeId));
        if (employee.getUser() == null || employee.getUser().getStatus() != User.UserStatus.active) {
            throw new BadRequestException("Employee account is not active");
        }
        return employee;
    }

    private void requireReassignable(Task task) {
        if (task.getStatus() == Task.TaskStatus.done || task.getStatus() == Task.TaskStatus.cancelled) {
            throw new ConflictException("Finished tasks cannot be reassigned");
        }
    }
}