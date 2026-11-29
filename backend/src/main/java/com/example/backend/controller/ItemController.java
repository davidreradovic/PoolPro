package com.example.backend.controller;

import com.example.backend.dto.CreateItemRequest;
import com.example.backend.dto.ItemResponse;
import com.example.backend.dto.PageResponse;
import com.example.backend.dto.UpdateItemRequest;
import com.example.backend.service.ItemService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping
    public PageResponse<ItemResponse> getAllItems(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "false") boolean inStock,
            @PageableDefault(size = 20, sort = "title") Pageable pageable) {
        return itemService.getAll(q, category, inStock, pageable);
    }

    @GetMapping("/categories")
    public List<String> getCategories() {
        return itemService.getCategories();
    }

    @GetMapping("/featured")
    public List<ItemResponse> getFeaturedItems() {
        return itemService.getFeatured();
    }

    @GetMapping("/{id}")
    public ItemResponse getItemById(@PathVariable Integer id) {
        return itemService.getById(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse createItem(@Valid @RequestBody CreateItemRequest request) {
        return itemService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ItemResponse updateItem(@PathVariable Integer id,
                                   @Valid @RequestBody UpdateItemRequest request) {
        return itemService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable Integer id) {
        itemService.delete(id);
    }
}