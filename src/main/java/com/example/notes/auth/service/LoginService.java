package com.example.notes.auth.service;

import com.example.notes.auth.security.AccessTokenService;
import com.example.notes.auth.security.IssuedAccessToken;
import com.example.notes.logging.LogSanitizer;
import com.example.notes.user.User;
import com.example.notes.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class LoginService {

    private static final Logger log = LoggerFactory.getLogger(LoginService.class);

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final AccessTokenService tokens;
    private final PasswordPolicy passwordPolicy;
    private final String dummyHash;

    LoginService(UserRepository users, PasswordEncoder passwords, AccessTokenService tokens,
                 PasswordPolicy passwordPolicy) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.passwordPolicy = passwordPolicy;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    public IssuedAccessToken login(String login, String password) {
        if (!passwordPolicy.fitsHashLimit(password)) {
            throw failedLogin(login);
        }
        Optional<User> account = users.findByLogin(login);
        String hash = account.map(User::getPasswordHash).orElse(dummyHash);
        if (!passwords.matches(password, hash) || account.isEmpty()) {
            throw failedLogin(login);
        }
        return tokens.issue(account.orElseThrow().getId());
    }

    private static BadCredentialsException failedLogin(String login) {
        log.info("Failed login for login={}", LogSanitizer.sanitize(login));
        return new BadCredentialsException("Invalid login or password.");
    }
}
