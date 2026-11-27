package com.example.backend.repository;

import com.example.backend.entity.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Integer> {

    List<Project> findByClient_IdClient(Integer idClient);

    List<Project> findBySupervisor_IdSupervisor(Integer idSupervisor);

    List<Project> findByPublicProjectTrue();

    @Override
    @EntityGraph(attributePaths = {"client", "client.user", "supervisor", "supervisor.user"})
    Page<Project> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"client", "client.user", "supervisor", "supervisor.user"})
    Page<Project> findByStatus(Project.ProjectStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"client", "client.user", "supervisor", "supervisor.user"})
    Page<Project> findByClient_IdClient(Integer idClient, Pageable pageable);
}