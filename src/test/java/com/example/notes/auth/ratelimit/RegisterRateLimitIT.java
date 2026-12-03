package com.example.notes.auth.ratelimit;

import com.example.notes.support.LogLines;
import com.example.notes.support.MySqlTestConfiguration;
import com.example.notes.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"app.register-rate-limit.attempts=5", "app.register-rate-limit.window-seconds=60"})
@AutoConfigureMockMvc
@Import(MySqlTestConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class RegisterRateLimitIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Test
    void sixthAttemptIsRejectedWithRetryAfterWhileOtherIpsAndLoginStayOpen(CapturedOutput output) throws Exception {
        String firstIp = "192.0.2.20";
        String secondIp = "192.0.2.21";
        String first = uniqueLogin();

        postFrom(firstIp, "/register", credentials(first, "register-password")).andExpect(status().isCreated());
        postFrom(firstIp, "/register", credentials(first, "register-password")).andExpect(status().isConflict());
        postFrom(firstIp, "/register", "{}").andExpect(status().isBadRequest());
        postFrom(firstIp, "/register", credentials(uniqueLogin(), "short")).andExpect(status().isBadRequest());
        postFrom(firstIp, "/register", credentials(uniqueLogin(), "register-password")).andExpect(status().isCreated());

        String blocked = uniqueLogin();
        var response = postFrom(firstIp, "/register", credentials(blocked, "register-password"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.detail").value("Too many registration attempts. Try again later."))
                .andExpect(jsonPath("$.instance").value("/register"))
                .andReturn().getResponse();
        assertThat(Long.parseLong(response.getHeader(HttpHeaders.RETRY_AFTER))).isBetween(1L, 60L);
        assertThat(LogLines.singleLineContaining(output, "Rate limit exceeded for POST /register"))
                .contains(" WARN [ip=" + firstIp + "]")
                .endsWith("retryAfterSeconds=" + response.getHeader(HttpHeaders.RETRY_AFTER));
        assertThat(users.findByLogin(blocked)).isEmpty();

        postFrom(secondIp, "/register", credentials(uniqueLogin(), "register-password")).andExpect(status().isCreated());
        postFrom(firstIp, "/login", credentials(first, "register-password")).andExpect(status().isOk());
    }

    private static String uniqueLogin() {
        return "reg-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static String credentials(String login, String password) {
        return """
                {"login":"%s","password":"%s"}
                """.formatted(login, password);
    }

    private ResultActions postFrom(String ip, String path, String body) throws Exception {
        return mvc.perform(post(path).with(request -> {
            request.setRemoteAddr(ip);
            return request;
        }).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
