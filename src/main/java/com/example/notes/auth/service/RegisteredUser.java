package com.example.notes.auth.service;

import com.example.notes.user.User;

import java.time.Instant;
import java.util.UUID;

public record RegisteredUser(UUID id, String login, Instant createdAt) {

    static RegisteredUser from(User user) {
        return new RegisteredUser(user.getId(), user.getLogin(), user.getCreatedAt());
    }
}
