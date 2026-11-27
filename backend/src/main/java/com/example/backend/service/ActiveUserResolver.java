package com.example.backend.service;

import com.example.backend.entity.User;
import com.example.backend.exception.ForbiddenException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.repository.UserRepository;
import org.springframework.stereotype.Component;

@Component
public class ActiveUserResolver {

    private final UserRepository userRepository;

    public ActiveUserResolver(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User require(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (user.getStatus() != User.UserStatus.active) {
            throw new ForbiddenException("Account is not active");
        }
        return user;
    }
}