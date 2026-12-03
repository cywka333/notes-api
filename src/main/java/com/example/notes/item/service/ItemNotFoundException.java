package com.example.notes.item.service;

public class ItemNotFoundException extends RuntimeException {

    public ItemNotFoundException() {
        super("Item not found.");
    }
}
