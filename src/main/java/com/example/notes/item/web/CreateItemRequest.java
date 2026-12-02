package com.example.notes.item.web;

import com.example.notes.web.JsonStringDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;

record CreateItemRequest(
        @JsonDeserialize(using = JsonStringDeserializer.class) @NotNull String title,
        @JsonDeserialize(using = JsonStringDeserializer.class) String content
) {
}
