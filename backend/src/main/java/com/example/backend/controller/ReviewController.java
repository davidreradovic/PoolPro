package com.example.backend.controller;

import com.example.backend.dto.CreateReviewRequest;
import com.example.backend.dto.ItemReviewResponse;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUser currentUser;

    public ReviewController(ReviewService reviewService, CurrentUser currentUser) {
        this.reviewService = reviewService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemReviewResponse createReview(@Valid @RequestBody CreateReviewRequest request) {
        return reviewService.create(currentUser.id(), request);
    }

    @PutMapping
    @PreAuthorize("hasRole('CLIENT')")
    public ItemReviewResponse updateReview(@Valid @RequestBody CreateReviewRequest request) {
        return reviewService.update(currentUser.id(), request);
    }

    @GetMapping("/item/{itemId}")
    public List<ItemReviewResponse> getReviewsForItem(@PathVariable Integer itemId) {
        return reviewService.getForItem(itemId);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    public List<ItemReviewResponse> getMyReviews() {
        return reviewService.getByClient(currentUser.id());
    }

    @GetMapping("/client/{clientId}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public List<ItemReviewResponse> getReviewsByClient(@PathVariable Integer clientId) {
        return reviewService.getByClient(clientId);
    }
}