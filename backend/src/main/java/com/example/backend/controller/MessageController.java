package com.example.backend.controller;

import com.example.backend.dto.ContactResponse;
import com.example.backend.dto.MessageResponse;
import com.example.backend.dto.PageResponse;
import com.example.backend.dto.SendMessageRequest;
import com.example.backend.security.CurrentUser;
import com.example.backend.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;
    private final CurrentUser currentUser;

    public MessageController(MessageService messageService, CurrentUser currentUser) {
        this.messageService = messageService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse sendMessage(@Valid @RequestBody SendMessageRequest request) {
        return messageService.send(currentUser.id(), request);
    }

    @GetMapping("/conversation")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<MessageResponse> getConversation(
            @RequestParam Integer partnerId,
            @PageableDefault(size = 50, sort = "idMessage", direction = Sort.Direction.DESC) Pageable pageable) {
        return messageService.getConversation(currentUser.id(), partnerId, pageable);
    }

    @GetMapping("/contacts")
    @PreAuthorize("isAuthenticated()")
    public List<ContactResponse> getExistingContacts() {
        return messageService.getContacts(currentUser.id());
    }

    @GetMapping("/unread")
    @PreAuthorize("isAuthenticated()")
    public List<MessageResponse> getUnreadMessages() {
        return messageService.getUnread(currentUser.id());
    }

    @PutMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public MessageResponse markAsRead(@PathVariable Integer id) {
        return messageService.markAsRead(currentUser.id(), id);
    }
}