package com.example.backend.repository;

import com.example.backend.entity.Supervisor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupervisorRepository extends JpaRepository<Supervisor, Integer> {
    boolean existsByUser_IdUser(Integer idUser);
    Optional<Supervisor> findByUser_IdUser(Integer idUser);

    @Override
    @EntityGraph(attributePaths = "user")
    List<Supervisor> findAll();
}