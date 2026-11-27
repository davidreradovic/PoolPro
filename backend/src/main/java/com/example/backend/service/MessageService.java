package com.example.backend.service;

import com.example.backend.dto.ContactResponse;
import com.example.backend.dto.MessageResponse;
import com.example.backend.dto.PageResponse;
import com.example.backend.dto.SendMessageRequest;
import com.example.backend.entity.Message;
import com.example.backend.entity.Supervisor;
import com.example.backend.entity.User;
import com.example.backend.exception.ForbiddenException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ContactMapper;
import com.example.backend.mapper.MessageMapper;
import com.example.backend.repository.MessageRepository;
import com.example.backend.repository.SupervisorRepository;
import com.example.backend.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class MessageService {

    private static final List<String> SORTABLE_FIELDS = List.of("idMessage", "timestamp");

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final SupervisorRepository supervisorRepository;
    private final RoleService roleService;
    private final MessageMapper messageMapper;
    private final ContactMapper contactMapper;

    public MessageService(MessageRepository messageRepository,
                          UserRepository userRepository,
                          SupervisorRepository supervisorRepository,
                          RoleService roleService,
                          MessageMapper messageMapper,
                          ContactMapper contactMapper) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.supervisorRepository = supervisorRepository;
        this.roleService = roleService;
        this.messageMapper = messageMapper;
        this.contactMapper = contactMapper;
    }

    @Transactional
    public MessageResponse send(Integer actorId, SendMessageRequest request) {
        User sender = loadActiveActor(actorId);
        User receiver = userRepository.findById(request.getReceiverId())
                .orElseThrow(() -> new ResourceNotFoundException("Receiver", request.getReceiverId()));

        if (!canSend(sender, roleService.roleOf(sender.getIdUser()), receiver)) {
            throw new ForbiddenException("You are not allowed to send messages to this user");
        }

        Message message = new Message();
        message.setSender(sender);
        message.setReceiver(receiver);
        message.setContent(request.getContent());
        message.setIsRead(false);

        return messageMapper.toResponse(messageRepository.save(message));
    }

    public PageResponse<MessageResponse> getConversation(Integer actorId, Integer partnerId, Pageable pageable) {
        SortValidator.requireSortableBy(pageable, SORTABLE_FIELDS);

        User actor = loadActiveActor(actorId);
        User partner = userRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", partnerId));

        if (!canOpenConversation(actor, partner)) {
            throw new ForbiddenException("Conversation is not allowed between these users");
        }

        Page<Message> page = messageRepository.findConversation(actorId, partnerId, pageable);
        return PageResponse.of(page, messageMapper.toResponseList(page.getContent()));
    }

    public List<ContactResponse> getContacts(Integer actorId) {
        User actor = loadActiveActor(actorId);

        Map<Integer, Integer> latestMessageByPartner = new HashMap<>();
        for (Message message : messageRepository.findBySender_IdUserOrReceiver_IdUser(actorId, actorId)) {
            Integer senderId = message.getSender().getIdUser();
            Integer partnerId = senderId.equals(actorId) ? message.getReceiver().getIdUser() : senderId;
            latestMessageByPartner.merge(partnerId, message.getIdMessage(), Math::max);
        }

        return userRepository.findAllById(latestMessageByPartner.keySet()).stream()
                .filter(partner -> partner.getStatus() == User.UserStatus.active)
                .filter(partner -> canOpenConversation(actor, partner))
                .sorted(Comparator.comparing((User partner) -> latestMessageByPartner.get(partner.getIdUser()))
                        .reversed())
                .map(this::toContact)
                .toList();
    }

    public List<ContactResponse> getRecipients(Integer actorId) {
        User actor = loadActiveActor(actorId);
        String actorRole = roleService.roleOf(actorId);

        // Ne-supervizori mogu pisati samo supervizorima, pa ne učitavamo sve korisnike
        List<User> candidates = RoleService.SUPERVISOR.equals(actorRole)
                ? userRepository.findAll()
                : supervisorRepository.findAll().stream().map(Supervisor::getUser).toList();

        return candidates.stream()
                .filter(user -> canSend(actor, actorRole, user))
                .map(this::toContact)
                .toList();
    }

    public List<ContactResponse> searchRecipients(Integer actorId, String username) {
        String query = username == null ? "" : username.trim();
        if (query.length() < 2) {
            return List.of();
        }

        User actor = loadActiveActor(actorId);
        String actorRole = roleService.roleOf(actorId);

        return userRepository.findTop10ByUsernameContainingIgnoreCaseAndStatus(query, User.UserStatus.active)
                .stream()
                .filter(user -> canSend(actor, actorRole, user))
                .map(this::toContact)
                .toList();
    }

    public List<MessageResponse> getUnread(Integer actorId) {
        loadActiveActor(actorId);
        return messageMapper.toResponseList(messageRepository.findByReceiver_IdUserAndIsReadFalse(actorId));
    }

    @Transactional
    public MessageResponse markAsRead(Integer actorId, Integer messageId) {
        loadActiveActor(actorId);

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", messageId));

        // Tuđa poruka izgleda kao da ne postoji
        if (!message.getReceiver().getIdUser().equals(actorId)) {
            throw new ResourceNotFoundException("Message", messageId);
        }

        message.setIsRead(true);
        return messageMapper.toResponse(messageRepository.save(message));
    }

    /** Sistemska poruka svim supervizorima (npr. prigovor na narudžbu). */
    @Transactional
    public void sendToAllSupervisors(User sender, String content) {
        List<Message> messages = supervisorRepository.findAll().stream()
                .filter(supervisor -> supervisor.getUser() != null)
                .map(supervisor -> {
                    Message message = new Message();
                    message.setSender(sender);
                    message.setReceiver(supervisor.getUser());
                    message.setContent(content);
                    message.setIsRead(false);
                    return message;
                })
                .toList();

        messageRepository.saveAll(messages);
    }

    // ---------- pravila i pomoćne metode ----------

    private User loadActiveActor(Integer actorId) {
        User user = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("User", actorId));
        if (user.getStatus() != User.UserStatus.active) {
            throw new ForbiddenException("Account is not active");
        }
        return user;
    }

    private boolean canSend(User from, String fromRole, User to) {
        if (from.getIdUser().equals(to.getIdUser())) {
            return false;
        }
        if (to.getStatus() != User.UserStatus.active) {
            return false;
        }
        if (RoleService.SUPERVISOR.equals(fromRole)) {
            return true;
        }
        if (RoleService.EMPLOYEE.equals(fromRole) || RoleService.CLIENT.equals(fromRole)) {
            return RoleService.SUPERVISOR.equals(roleService.roleOf(to.getIdUser()));
        }
        return false;
    }

    private boolean canOpenConversation(User a, User b) {
        return canSend(a, roleService.roleOf(a.getIdUser()), b)
                || canSend(b, roleService.roleOf(b.getIdUser()), a);
    }

    private ContactResponse toContact(User user) {
        return contactMapper.toResponse(user, roleService.roleOf(user.getIdUser()));
    }
}