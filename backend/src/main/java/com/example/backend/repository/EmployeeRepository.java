package com.example.backend.repository;

import com.example.backend.entity.Employee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Integer> {
    boolean existsByUser_IdUser(Integer idUser);

    @EntityGraph(attributePaths = "user")
    Optional<Employee> findByUser_IdUser(Integer idUser);

    @Override
    @EntityGraph(attributePaths = "user")
    List<Employee> findAll();
}