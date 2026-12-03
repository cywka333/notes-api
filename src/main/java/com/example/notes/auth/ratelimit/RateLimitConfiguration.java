package com.example.notes.auth.ratelimit;

import io.github.bucket4j.TimeMeter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RateLimitSettings.class)
public class RateLimitConfiguration {

    @Bean
    public RateLimiter loginRateLimiter(RateLimitSettings settings) {
        return new RateLimiter(settings.loginRateLimit(), TimeMeter.SYSTEM_NANOTIME);
    }

    @Bean
    public RateLimiter registerRateLimiter(RateLimitSettings settings) {
        return new RateLimiter(settings.registerRateLimit(), TimeMeter.SYSTEM_NANOTIME);
    }
}
