package com.example.notes.auth.ratelimit;

import jakarta.validation.constraints.Min;

public record RateLimitProperties(@Min(1) int attempts, @Min(1) int windowSeconds) {
}
