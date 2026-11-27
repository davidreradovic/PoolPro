package com.example.backend.controller;

import com.example.backend.dto.ItemPhotoRequest;
import com.example.backend.dto.ItemPhotoResponse;
import com.example.backend.service.ItemPhotoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/item-photos")
public class ItemPhotoController {

    private final ItemPhotoService itemPhotoService;

    public ItemPhotoController(ItemPhotoService itemPhotoService) {
        this.itemPhotoService = itemPhotoService;
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemPhotoResponse addItemPhoto(@Valid @RequestBody ItemPhotoRequest request) {
        return itemPhotoService.addByPath(request);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemPhotoResponse uploadItemPhoto(
            @RequestParam Integer itemId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "false") boolean replaceExisting) {
        return itemPhotoService.upload(itemId, file, title, replaceExisting);
    }

    @GetMapping("/item/{itemId}")
    public List<ItemPhotoResponse> getItemPhotos(@PathVariable Integer itemId) {
        return itemPhotoService.getPhotos(itemId);
    }
}