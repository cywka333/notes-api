package com.example.notes.auth.security;

import com.example.notes.web.ProblemDetailResponseWriter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemDetailAuthenticationEntryPointTest {

    private final ObjectMapper json = Jackson2ObjectMapperBuilder.json().build();
    private final ProblemDetailResponseWriter writer = new ProblemDetailResponseWriter(json);

    @Test
    void missingAuthenticationKeepsTheBearerChallengeAndWritesAProblem() throws Exception {
        var request = new MockHttpServletRequest("GET", "/items");
        var response = new MockHttpServletResponse();

        new ProblemDetailAuthenticationEntryPoint(writer)
                .commence(request, response, new InsufficientAuthenticationException("missing"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getHeader(HttpHeaders.WWW_AUTHENTICATE)).isEqualTo("Bearer");
        assertProblem(response, 401, ProblemDetailAuthenticationEntryPoint.DETAIL, "/items");
    }

    private void assertProblem(MockHttpServletResponse response, int status, String detail, String instance)
            throws Exception {
        assertThat(MediaType.parseMediaType(response.getContentType()))
                .satisfies(type -> assertThat(type.isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue());
        JsonNode body = json.readTree(response.getContentAsByteArray());
        assertThat(body.required("status").intValue()).isEqualTo(status);
        assertThat(body.required("detail").asText()).isEqualTo(detail);
        assertThat(body.required("instance").asText()).isEqualTo(instance);
    }
}
