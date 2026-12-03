package com.example.notes.item.permission;

public class SelfSharingException extends RuntimeException {

    SelfSharingException() {
        super("The owner already has access to this item.");
    }
}
