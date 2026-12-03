package com.example.notes.item.web;

import com.example.notes.item.permission.ItemRole;
import com.example.notes.item.persistence.ListedItem;

import java.time.Instant;
import java.util.UUID;

record ListedItemResponse(UUID id, String title, String content, Integer version, UUID ownerId,
                          ItemRole myRole, Instant updatedAt) {

    static ListedItemResponse from(ListedItem item) {
        return new ListedItemResponse(item.id(), item.title(), item.content(), item.version(), item.ownerId(),
                ItemRole.valueOf(item.myRole()), item.updatedAt());
    }
}
