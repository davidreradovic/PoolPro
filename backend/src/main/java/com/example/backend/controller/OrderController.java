package com.example.backend.controller;

import com.example.backend.dto.*;
import com.example.backend.entity.Order;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final CurrentUser currentUser;

    public OrderController(OrderService orderService, CurrentUser currentUser) {
        this.orderService = orderService;
        this.currentUser = currentUser;
    }

    @PostMapping("/checkout")
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@Valid @RequestBody CheckoutRequest request) {
        return orderService.checkout(currentUser.id(), request);
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    public PageResponse<OrderResponse> getAllOrders(
            @RequestParam(required = false) Order.OrderStatus status,
            @PageableDefault(size = 20, sort = "idOrder", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.getAll(status, pageable);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    public PageResponse<OrderResponse> getMyOrders(
            @PageableDefault(size = 20, sort = "idOrder", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.getByClient(currentUser.id(), pageable);
    }

    @GetMapping("/client/{clientId}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public PageResponse<OrderResponse> getOrdersByClient(
            @PathVariable Integer clientId,
            @PageableDefault(size = 20, sort = "idOrder", direction = Sort.Direction.DESC) Pageable pageable) {
        return orderService.getByClient(clientId, pageable);
    }

    @GetMapping("/{orderId}")
    @PreAuthorize("hasAnyRole('CLIENT', 'SUPERVISOR')")
    public OrderResponse getOrderById(@PathVariable Integer orderId) {
        return orderService.getOrder(orderId, currentUser.get());
    }

    @PutMapping("/{orderId}/status")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public OrderResponse updateOrderStatus(@PathVariable Integer orderId,
                                           @RequestParam Order.OrderStatus status) {
        return orderService.updateStatus(orderId, status);
    }

    @PostMapping("/{orderId}/complaints")
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderComplaintResponse createComplaint(@PathVariable Integer orderId,
                                                  @Valid @RequestBody CreateComplaintRequest request) {
        return orderService.createComplaint(orderId, request, currentUser.get());
    }

    @GetMapping("/{orderId}/complaints")
    @PreAuthorize("hasAnyRole('CLIENT', 'SUPERVISOR')")
    public List<OrderComplaintResponse> getComplaints(@PathVariable Integer orderId) {
        return orderService.getComplaints(orderId, currentUser.get());
    }
}