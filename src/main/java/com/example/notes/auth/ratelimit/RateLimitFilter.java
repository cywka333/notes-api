package com.example.notes.auth.ratelimit;

import com.example.notes.web.ProblemDetailResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public final class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final HttpMethod method;
    private final String path;
    private final RequestMatcher limitedRequests;
    private final RateLimiter limiter;
    private final String rejectionDetail;
    private final ProblemDetailResponseWriter writer;

    public RateLimitFilter(HttpMethod method, String path, RateLimiter limiter, String rejectionDetail,
                           ProblemDetailResponseWriter writer) {
        this.method = method;
        this.path = path;
        this.limitedRequests = PathPatternRequestMatcher.withDefaults().matcher(method, path);
        this.limiter = limiter;
        this.rejectionDetail = rejectionDetail;
        this.writer = writer;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !limitedRequests.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        long retryAfter = limiter.retryAfterSeconds(request.getRemoteAddr());
        if (retryAfter == 0) {
            chain.doFilter(request, response);
            return;
        }

        log.warn("Rate limit exceeded for {} {}, retryAfterSeconds={}", method, path, retryAfter);
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(retryAfter));
        writer.write(request, response, ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, rejectionDetail));
    }
}
