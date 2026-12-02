package com.example.notes.item.history;

import java.time.Instant;

public record ItemHistoryEntry(long revision, ItemChangeType revisionType, Instant timestamp,
                               String changedBy, String title, String content) {
}
