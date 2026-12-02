package com.example.notes.item.permission;

import com.example.notes.item.model.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ItemAccessPolicy {

    private static final Logger log = LoggerFactory.getLogger(ItemAccessPolicy.class);

    private enum RequiredAccess { READ, EDIT, OWNER }

    private final ItemPermissionRepository permissions;

    public ItemAccessPolicy(ItemPermissionRepository permissions) {
        this.permissions = permissions;
    }

    public void requireRead(Item item, UUID callerId) {
        if (!isOwner(item, callerId) && permissions.findByItemIdAndUserId(item.getId(), callerId).isEmpty()) {
            throw denied(item, callerId, RequiredAccess.READ, "Read access is required for this item.");
        }
    }

    public void requireEdit(Item item, UUID callerId) {
        if (isOwner(item, callerId)) {
            return;
        }
        permissions.findByItemIdAndUserId(item.getId(), callerId)
                .filter(permission -> permission.getRole() == PermissionRole.EDITOR)
                .orElseThrow(() -> denied(item, callerId, RequiredAccess.EDIT, "Edit access is required for this item."));
    }

    public void requireOwner(Item item, UUID callerId) {
        if (!isOwner(item, callerId)) {
            throw denied(item, callerId, RequiredAccess.OWNER, "Only the item owner can perform this operation.");
        }
    }

    private static boolean isOwner(Item item, UUID callerId) {
        return item.getOwner().getId().equals(callerId);
    }

    private static AccessDeniedException denied(Item item, UUID callerId, RequiredAccess required, String reason) {
        log.info("Item access denied for userId={} itemId={} required={}", callerId, item.getId(), required);
        return new AccessDeniedException(reason);
    }
}
