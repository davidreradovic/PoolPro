package com.example.backend.security;

import java.security.Principal;

public record AuthenticatedUser(Integer id, String username, String role) implements Principal {
    @Override
    public String getName() {
        return username;
    }
}