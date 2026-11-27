package com.example.backend.controller;

import com.example.backend.dto.AddToCartRequest;
import com.example.backend.dto.CartResponse;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;
    private final CurrentUser currentUser;

    public CartController(CartService cartService, CurrentUser currentUser) {
        this.cartService = cartService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @PreAuthorize("hasRole('CLIENT')")
    public CartResponse getMyCart() {
        return cartService.getCart(currentUser.id());
    }

    // Zadržano jer je stari GET /{clientId} dozvoljavao i supervizoru; obrišite ako ga frontend ne koristi
    @GetMapping("/client/{clientId}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public CartResponse getClientCart(@PathVariable Integer clientId) {
        return cartService.getCart(clientId);
    }

    @PostMapping("/add")
    @PreAuthorize("hasRole('CLIENT')")
    public CartResponse addItem(@Valid @RequestBody AddToCartRequest request) {
        return cartService.addItem(currentUser.id(), request);
    }

    @PutMapping("/update")
    @PreAuthorize("hasRole('CLIENT')")
    public CartResponse updateQuantity(@Valid @RequestBody AddToCartRequest request) {
        return cartService.updateQuantity(currentUser.id(), request);
    }

    @DeleteMapping("/remove/{itemId}")
    @PreAuthorize("hasRole('CLIENT')")
    public CartResponse removeItem(@PathVariable Integer itemId) {
        return cartService.removeItem(currentUser.id(), itemId);
    }

    @DeleteMapping("/clear")
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearCart() {
        cartService.clear(currentUser.id());
    }
}