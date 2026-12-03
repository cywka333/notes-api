package com.example.notes.auth.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @ParameterizedTest
    @ValueSource(strings = {"12345678", "😀😀😀😀😀😀😀😀"})
    void acceptsEightCodePoints(String password) {
        assertThatCode(() -> policy.requireAcceptable(password)).doesNotThrowAnyException();
    }

    @Test
    void acceptsExactly72Utf8Bytes() {
        String password = "ą".repeat(36);
        assertThat(policy.fitsHashLimit(password)).isTrue();
        assertThatCode(() -> policy.requireAcceptable(password)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1234567", "😀😀😀😀😀😀😀"})
    void rejectsFewerThanEightCodePoints(String password) {
        assertThatThrownBy(() -> policy.requireAcceptable(password)).isInstanceOf(InvalidPasswordException.class);
    }

    @Test
    void rejectsMoreThan72Utf8Bytes() {
        String password = "ą".repeat(36) + "x";
        assertThat(policy.fitsHashLimit(password)).isFalse();
        assertThatThrownBy(() -> policy.requireAcceptable(password)).isInstanceOf(InvalidPasswordException.class);
    }

    @Test
    void hashLimitIgnoresTheMinimumLength() {
        assertThat(policy.fitsHashLimit("short")).isTrue();
    }
}
