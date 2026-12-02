package com.example.notes.web;

import com.example.notes.auth.service.InvalidPasswordException;
import com.example.notes.auth.service.LoginAlreadyTakenException;
import com.example.notes.item.model.InvalidItemException;
import com.example.notes.item.permission.SelfSharingException;
import com.example.notes.item.permission.SharingTargetNotFoundException;
import com.example.notes.item.service.ItemNotFoundException;
import com.example.notes.item.service.ItemVersionConflictException;
import com.example.notes.item.service.UnknownTokenSubjectException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INVALID_TOKEN_CHALLENGE = "Bearer error=\"invalid_token\", "
            + "error_description=\"%s\", error_uri=\"https://tools.ietf.org/html/rfc6750#section-3.1\"";

    @ExceptionHandler({ItemNotFoundException.class, SharingTargetNotFoundException.class})
    ProblemDetail notFound(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler({SelfSharingException.class, InvalidPasswordException.class, InvalidItemException.class})
    ProblemDetail badRequest(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(ItemVersionConflictException.class)
    ProblemDetail versionConflict(ItemVersionConflictException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setProperty("currentVersion", exception.currentVersion());
        return problem;
    }

    @ExceptionHandler(LoginAlreadyTakenException.class)
    ProblemDetail loginAlreadyTaken() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Login is already taken.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail invalidCredentials(BadCredentialsException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler(UnknownTokenSubjectException.class)
    ResponseEntity<ProblemDetail> unknownTokenSubject(UnknownTokenSubjectException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, INVALID_TOKEN_CHALLENGE.formatted(exception.getMessage()))
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail accessDenied(AccessDeniedException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, exception.getMessage());
    }
}
