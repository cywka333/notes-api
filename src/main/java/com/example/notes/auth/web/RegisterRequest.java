package com.example.notes.auth.web;

import com.example.notes.web.JsonStringDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.CodePointLength;

record RegisterRequest(
        @JsonDeserialize(using = JsonStringDeserializer.class)
        @NotBlank @CodePointLength(min = 3, max = 64) String login,
        @JsonDeserialize(using = JsonStringDeserializer.class)
        @NotNull String password
) {
    @Override
    public String toString() {
        return "RegisterRequest[login=" + login + "]";
    }
}
