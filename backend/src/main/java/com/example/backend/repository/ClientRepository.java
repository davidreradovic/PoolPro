package com.example.backend.repository;

import com.example.backend.entity.Client;
import com.example.backend.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClientRepository extends JpaRepository<Client, Integer> {
    boolean existsByUser_IdUser(Integer idUser);

    @EntityGraph(attributePaths = "user")
    List<Client> findByUser_Status(User.UserStatus status);
}