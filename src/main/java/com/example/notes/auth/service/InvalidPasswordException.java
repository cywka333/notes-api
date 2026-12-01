package com.example.notes.auth.service;

public class InvalidPasswordException extends RuntimeException {

    InvalidPasswordException() {
        super("Password must contain at least 8 characters and fit within 72 UTF-8 bytes.");
    }
}
