package com.example.notes.auth.service;

import com.example.notes.user.User;
import com.example.notes.user.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;

    RegistrationService(UserRepository users, PasswordEncoder passwordEncoder, PasswordPolicy passwordPolicy) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
    }

    @Transactional
    public RegisteredUser register(String login, String rawPassword) {
        passwordPolicy.requireAcceptable(rawPassword);
        User user = new User(login, passwordEncoder.encode(rawPassword));
        try {
            return RegisteredUser.from(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation) {
                String constraint = violation.getConstraintName();
                if ("uk_users_login".equals(constraint) || "users.uk_users_login".equals(constraint)) {
                    throw new LoginAlreadyTakenException(exception);
                }
            }
            throw exception;
        }
    }
}
