package com.example.notes.logging;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LogSanitizerTest {

    @Test
    void keepsOrdinaryTextUnchanged() {
        assertThat(LogSanitizer.sanitize("ewa.login-ąę")).isEqualTo("ewa.login-ąę");
    }

    @Test
    void neutralizesControlLineSeparatorAndFormatCharacters() {
        assertThat(LogSanitizer.sanitize("a\r\nb\tc\u0000d\u2028e\u2029f\u202Eg\u0085h"))
                .isEqualTo("a??b?c?d?e?f?g?h");
    }

    @Test
    void truncatesToTheCodePointLimitWithoutSplittingSurrogatePairs() {
        String emoji = "\uD83D\uDE00";

        String sanitized = LogSanitizer.sanitize(emoji.repeat(LogSanitizer.MAX_CODE_POINTS + 10));

        assertThat(sanitized.codePointCount(0, sanitized.length())).isEqualTo(LogSanitizer.MAX_CODE_POINTS);
        assertThat(sanitized).isEqualTo(emoji.repeat(LogSanitizer.MAX_CODE_POINTS));
    }

    @Test
    void rendersAMissingValueAsNull() {
        assertThat(LogSanitizer.sanitize(null)).isEqualTo("null");
    }
}
