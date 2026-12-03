package com.example.notes.item.web;

import com.example.notes.item.service.EditItemCommand;
import com.example.notes.web.JsonStringDeserializer;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

class PatchItemRequest {

    @NotNull @PositiveOrZero
    private Integer version;

    private String title;
    private String content;
    private boolean contentPresent;

    @JsonSetter(value = "version", nulls = Nulls.FAIL)
    void setVersion(JsonNode value) {
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new IllegalArgumentException("Version must be an integer.");
        }
        version = value.intValue();
    }

    @JsonSetter(value = "title", nulls = Nulls.FAIL)
    @JsonDeserialize(using = JsonStringDeserializer.class)
    void setTitle(String value) {
        title = value;
    }

    @JsonSetter("content")
    @JsonDeserialize(using = JsonStringDeserializer.class)
    void setContent(String value) {
        contentPresent = true;
        content = value;
    }

    EditItemCommand toCommand() {
        return new EditItemCommand(version, title, contentPresent, content);
    }
}
