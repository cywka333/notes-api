package com.example.notes.auth.security;

import com.example.notes.auth.ratelimit.RateLimitFilter;
import com.example.notes.auth.ratelimit.RateLimiter;
import com.example.notes.web.ProblemDetailResponseWriter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
class SecurityConfiguration {

    private static final String LOGIN_PATH = "/login";
    private static final String REGISTER_PATH = "/register";
    private static final RequestMatcher LOGIN = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, LOGIN_PATH);
    private static final RequestMatcher REGISTER = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, REGISTER_PATH);

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http,
                                    @Qualifier("loginRateLimiter") RateLimiter loginRateLimiter,
                                    @Qualifier("registerRateLimiter") RateLimiter registerRateLimiter,
                                    ObjectMapper json) throws Exception {
        var problems = new ProblemDetailResponseWriter(json);
        var loginLimit = new RateLimitFilter(HttpMethod.POST, LOGIN_PATH, loginRateLimiter,
                "Too many login attempts. Try again later.", problems);
        var registerLimit = new RateLimitFilter(HttpMethod.POST, REGISTER_PATH, registerRateLimiter,
                "Too many registration attempts. Try again later.", problems);
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(loginLimit, BearerTokenAuthenticationFilter.class)
                .addFilterBefore(registerLimit, BearerTokenAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(REGISTER).permitAll()
                        .requestMatchers(LOGIN).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(new ProblemDetailAuthenticationEntryPoint(problems))
                        .accessDeniedHandler(new ProblemDetailAccessDeniedHandler(problems)))
                .build();
    }
}
