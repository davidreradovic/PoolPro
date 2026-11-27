package com.example.backend.controller;

import com.example.backend.dto.CreateItemCommentRequest;
import com.example.backend.dto.ItemCommentResponse;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.ItemCommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/item-comments")
public class ItemCommentController {

    private final ItemCommentService itemCommentService;
    private final CurrentUser currentUser;

    public ItemCommentController(ItemCommentService itemCommentService, CurrentUser currentUser) {
        this.itemCommentService = itemCommentService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemCommentResponse createComment(@Valid @RequestBody CreateItemCommentRequest request) {
        return itemCommentService.create(request, currentUser.id());
    }

    @GetMapping("/item/{itemId}")
    public List<ItemCommentResponse> getCommentsByItem(@PathVariable Integer itemId) {
        return itemCommentService.getComments(itemId);
    }
}