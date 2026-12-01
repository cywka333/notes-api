package com.example.notes.item.service;

public class UnknownTokenSubjectException extends RuntimeException {

    UnknownTokenSubjectException() {
        super("Unknown token subject.");
    }
}
