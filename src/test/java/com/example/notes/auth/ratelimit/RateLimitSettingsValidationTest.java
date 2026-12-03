package com.example.notes.auth.ratelimit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitSettingsValidationTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(RateLimitConfiguration.class)
            .withPropertyValues(
                    "app.login-rate-limit.attempts=5",
                    "app.login-rate-limit.window-seconds=60",
                    "app.register-rate-limit.attempts=5",
                    "app.register-rate-limit.window-seconds=60");

    @Test
    void startsWithTwoIndependentLimitersForValidSettings() {
        context.run(started -> {
            assertThat(started).hasNotFailed();
            assertThat(started).getBeans(RateLimiter.class).containsOnlyKeys("loginRateLimiter", "registerRateLimiter");
            assertThat(started.getBean("loginRateLimiter")).isNotSameAs(started.getBean("registerRateLimiter"));
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "app.login-rate-limit.attempts",
            "app.login-rate-limit.window-seconds",
            "app.register-rate-limit.attempts",
            "app.register-rate-limit.window-seconds"})
    void refusesToStartWhenAnyLimitIsZero(String property) {
        context.withPropertyValues(property + "=0").run(started -> {
            assertThat(started).hasFailed();
            assertThat(started.getStartupFailure()).hasRootCauseInstanceOf(BindValidationException.class);
        });
    }

    @Test
    void refusesToStartWhenARateLimitIsMissing() {
        new ApplicationContextRunner()
                .withUserConfiguration(RateLimitConfiguration.class)
                .withPropertyValues("app.login-rate-limit.attempts=5", "app.login-rate-limit.window-seconds=60")
                .run(started -> assertThat(started).hasFailed());
    }
}
