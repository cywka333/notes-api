package com.example.notes.item.model;

public class InvalidItemException extends RuntimeException {

    InvalidItemException(String message) {
        super(message);
    }
}
