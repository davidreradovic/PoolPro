package com.example.backend.controller;

import com.example.backend.dto.ItemPhotoRequest;
import com.example.backend.dto.ItemPhotoResponse;
import com.example.backend.dto.TaskPhotoRequest;
import com.example.backend.dto.TaskPhotoResponse;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.ItemPhotoService;
import com.example.backend.service.TaskPhotoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/photos")
public class PhotoController {

    private final TaskPhotoService taskPhotoService;
    private final ItemPhotoService itemPhotoService;
    private final CurrentUser currentUser;

    public PhotoController(TaskPhotoService taskPhotoService,
                           ItemPhotoService itemPhotoService,
                           CurrentUser currentUser) {
        this.taskPhotoService = taskPhotoService;
        this.itemPhotoService = itemPhotoService;
        this.currentUser = currentUser;
    }

    @PostMapping("/task/{taskId}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'SUPERVISOR', 'CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskPhotoResponse addTaskPhoto(@PathVariable Integer taskId,
                                          @Valid @RequestBody TaskPhotoRequest request) {
        return taskPhotoService.addByPath(taskId, request, currentUser.get());
    }

    @PostMapping(value = "/task/{taskId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'SUPERVISOR', 'CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskPhotoResponse uploadTaskPhoto(@PathVariable Integer taskId,
                                             @RequestParam("file") MultipartFile file) {
        return taskPhotoService.upload(taskId, file, currentUser.get());
    }

    @GetMapping("/task/{taskId}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'SUPERVISOR', 'CLIENT')")
    public List<TaskPhotoResponse> getTaskPhotos(@PathVariable Integer taskId) {
        return taskPhotoService.getPhotos(taskId, currentUser.get());
    }

    @PostMapping("/item")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemPhotoResponse addItemPhoto(@Valid @RequestBody ItemPhotoRequest request) {
        return itemPhotoService.addByPath(request);
    }

    @GetMapping("/item/{itemId}")
    public List<ItemPhotoResponse> getItemPhotos(@PathVariable Integer itemId) {
        return itemPhotoService.getPhotos(itemId);
    }
}