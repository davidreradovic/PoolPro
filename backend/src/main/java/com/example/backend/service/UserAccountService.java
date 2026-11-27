package com.example.backend.service;

import com.example.backend.dto.ClientResponse;
import com.example.backend.dto.PageResponse;
import com.example.backend.dto.UserResponse;
import com.example.backend.entity.User;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.mapper.ClientMapper;
import com.example.backend.mapper.UserMapper;
import com.example.backend.repository.ClientRepository;
import com.example.backend.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserAccountService {

    private static final List<String> SORTABLE_FIELDS =
            List.of("idUser", "username", "firstName", "lastName", "email", "status");

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final RefreshTokenService refreshTokenService;
    private final UserMapper userMapper;
    private final ClientMapper clientMapper;

    public UserAccountService(UserRepository userRepository,
                              ClientRepository clientRepository,
                              RefreshTokenService refreshTokenService,
                              UserMapper userMapper,
                              ClientMapper clientMapper) {
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.refreshTokenService = refreshTokenService;
        this.userMapper = userMapper;
        this.clientMapper = clientMapper;
    }

    public PageResponse<UserResponse> getAll(User.UserStatus status, Pageable pageable) {
        SortValidator.requireSortableBy(pageable, SORTABLE_FIELDS);
        Page<User> page = status == null
                ? userRepository.findAll(pageable)
                : userRepository.findByStatus(status, pageable);
        return PageResponse.of(page, userMapper.toResponseList(page.getContent()));
    }

    public List<ClientResponse> getActiveClients() {
        return clientMapper.toResponseList(clientRepository.findByUser_Status(User.UserStatus.active));
    }

    @Transactional
    public UserResponse changeStatus(Integer userId, User.UserStatus status, Integer actorId) {
        if (status == User.UserStatus.inactive && userId.equals(actorId)) {
            throw new BadRequestException("You cannot deactivate your own account");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (user.getStatus() != status) {
            user.setStatus(status);
            userRepository.save(user);

            if (status == User.UserStatus.inactive) {
                refreshTokenService.revokeAllForUser(userId);
            }
        }
        return userMapper.toResponse(user);
    }
}