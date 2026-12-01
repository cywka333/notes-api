package com.example.notes.auth.service;

public class InvalidPasswordException extends RuntimeException {

    InvalidPasswordException() {
        super("Password must contain at least %d characters and fit within %d UTF-8 bytes."
                .formatted(PasswordPolicy.MIN_CODE_POINTS, PasswordPolicy.MAX_UTF8_BYTES));
    }
}
