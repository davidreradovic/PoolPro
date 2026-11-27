package com.example.backend.repository;

import com.example.backend.entity.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Integer> {

    @EntityGraph(attributePaths = {"project", "employee", "employee.user"})
    List<Task> findByProject_IdProject(Integer idProject);

    List<Task> findByEmployee_IdEmployee(Integer idEmployee);

    boolean existsByProject_IdProjectAndEmployee_IdEmployee(Integer idProject, Integer idEmployee);

    @Override
    @EntityGraph(attributePaths = {"project", "employee", "employee.user"})
    Page<Task> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"project", "employee", "employee.user"})
    Page<Task> findByStatus(Task.TaskStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"project", "employee", "employee.user"})
    Page<Task> findByEmployee_IdEmployee(Integer idEmployee, Pageable pageable);
}