package com.example.notes.item.web;

import com.example.notes.item.history.ItemHistoryEntry;
import com.example.notes.item.history.ItemHistoryService;
import com.example.notes.item.service.CreatedItem;
import com.example.notes.item.service.ItemEditingService;
import com.example.notes.item.service.ItemService;
import com.example.notes.item.service.UpdatedItem;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/items")
class ItemController {

    private final ItemService items;
    private final ItemEditingService editing;
    private final ItemHistoryService history;

    ItemController(ItemService items, ItemEditingService editing, ItemHistoryService history) {
        this.items = items;
        this.editing = editing;
        this.history = history;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    CreatedItem create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateItemRequest request) {
        return items.create(UUID.fromString(jwt.getSubject()), request.title(), request.content());
    }

    @PatchMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    UpdatedItem edit(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PatchItemRequest patch) {
        return editing.edit(id, UUID.fromString(jwt.getSubject()), patch.toCommand());
    }

    @GetMapping
    List<ListedItemResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return items.list(UUID.fromString(jwt.getSubject())).stream().map(ListedItemResponse::from).toList();
    }

    @GetMapping("/{id}/history")
    List<ItemHistoryEntry> history(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return history.getHistory(id, UUID.fromString(jwt.getSubject()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        items.delete(UUID.fromString(jwt.getSubject()), id);
    }
}
