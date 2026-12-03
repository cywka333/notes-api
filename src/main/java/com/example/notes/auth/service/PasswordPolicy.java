package com.example.notes.auth.service;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class PasswordPolicy {

    static final int MIN_CODE_POINTS = 8;
    static final int MAX_UTF8_BYTES = 72;

    public void requireAcceptable(String password) {
        if (password.codePointCount(0, password.length()) < MIN_CODE_POINTS || !fitsHashLimit(password)) {
            throw new InvalidPasswordException();
        }
    }

    public boolean fitsHashLimit(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= MAX_UTF8_BYTES;
    }
}
