package com.example.notes.auth.ratelimit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app")
public record RateLimitSettings(@Valid @NotNull RateLimitProperties loginRateLimit,
                                @Valid @NotNull RateLimitProperties registerRateLimit) {
}
