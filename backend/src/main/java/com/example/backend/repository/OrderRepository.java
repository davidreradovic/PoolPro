package com.example.backend.repository;

import com.example.backend.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;

// OrderRepository
public interface OrderRepository extends JpaRepository<Order, Integer> {

    List<Order> findByClient_IdClient(Integer clientId);   // ostavite ako se negdje koristi

    @Override
    @EntityGraph(attributePaths = {"client", "client.user"})
    Page<Order> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"client", "client.user"})
    Page<Order> findByStatus(Order.OrderStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"client", "client.user"})
    Page<Order> findByClient_IdClient(Integer clientId, Pageable pageable);
}