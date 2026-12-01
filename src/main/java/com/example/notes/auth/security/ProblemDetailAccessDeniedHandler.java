package com.example.notes.auth.security;

import com.example.notes.web.ProblemDetailResponseWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

/**
 * Keeps the status and {@code WWW-Authenticate} challenge of {@link BearerTokenAccessDeniedHandler}
 * and adds a ProblemDetail body.
 */
final class ProblemDetailAccessDeniedHandler implements AccessDeniedHandler {

    static final String DETAIL = "Access is denied.";

    private final AccessDeniedHandler challenge = new BearerTokenAccessDeniedHandler();
    private final ProblemDetailResponseWriter writer;

    ProblemDetailAccessDeniedHandler(ProblemDetailResponseWriter writer) {
        this.writer = writer;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException, ServletException {
        challenge.handle(request, response, exception);
        writer.write(request, response,
                ProblemDetail.forStatusAndDetail(HttpStatus.valueOf(response.getStatus()), DETAIL));
    }
}
