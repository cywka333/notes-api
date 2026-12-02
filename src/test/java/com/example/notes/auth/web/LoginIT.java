package com.example.notes.auth.web;

import com.example.notes.support.LogLines;
import com.example.notes.support.MySqlTestConfiguration;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.KeyGenerator;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"app.jwt.ttl-seconds=3600", "app.login-rate-limit.attempts=100"})
@AutoConfigureMockMvc
@Import({MySqlTestConfiguration.class, LoginIT.ProtectedEndpoint.class})
@ExtendWith(OutputCaptureExtension.class)
class LoginIT {

    private static final String TOKEN_ISSUER = "urn:notes-api";

    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    static class ProtectedEndpoint {
        @GetMapping("/test/principal")
        String principal(@AuthenticationPrincipal Jwt jwt) {
            return jwt.getSubject();
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JwtDecoder decoder;

    @Autowired
    private JwtEncoder encoder;

    @Test
    void registeredUserCanLogInAndUseTheToken() throws Exception {
        String password = "  ewa1234  ";
        String credentials = credentials("Ewa.Login", password);
        String id = json.readTree(postJson("/register", credentials).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).required("id").asText();

        String body = postJson("/login", credentials("ewa.login", password))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andReturn().getResponse().getContentAsString();

        JsonNode response = json.readTree(body);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.required("expiresIn").longValue()).isEqualTo(3600);
        String token = response.required("token").asText();
        Jwt jwt = decoder.decode(token);
        assertThat(jwt.getSubject()).isEqualTo(id);
        assertThat(jwt.getHeaders()).containsEntry("alg", "HS256");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(1));

        mvc.perform(get("/test/principal").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(id));
    }

    @Test
    void unknownLoginAndWrongPasswordHaveTheSameResponse() throws Exception {
        String login = "known.user";
        postJson("/register", credentials(login, "known-password")).andExpect(status().isCreated());
        for (String attemptedLogin : new String[]{login, "absent.user"}) {
            postJson("/login", credentials(attemptedLogin, "wrong-password"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("Invalid login or password."))
                    .andExpect(jsonPath("$.token").doesNotExist());
        }
    }

    @Test
    void failedLoginIsLoggedWithLoginAndClientIpButWithoutThePassword(CapturedOutput output) throws Exception {
        String login = "logged." + UUID.randomUUID();
        String password = "secret-" + UUID.randomUUID();

        postJsonFrom("198.51.100.7", "/login", credentials(login, password)).andExpect(status().isUnauthorized());

        String line = LogLines.singleLineContaining(output, "Failed login for login=" + login);
        assertThat(line).contains(" INFO [ip=198.51.100.7]");
        assertThat(output.getAll()).doesNotContain(password);
    }

    @Test
    void failedLoginLogNeutralizesLineBreaksInTheLogin(CapturedOutput output) throws Exception {
        String marker = UUID.randomUUID().toString().substring(0, 8);
        String forgedLogin = "victim\r\n INFO [ip=10.0.0.1] forged entry " + marker;

        postJsonFrom("198.51.100.8", "/login", credentials(forgedLogin, "wrong-password"))
                .andExpect(status().isUnauthorized());

        String line = LogLines.singleLineContaining(output, marker);
        assertThat(line).contains(" INFO [ip=198.51.100.8]")
                .contains("Failed login for login=victim?? INFO [ip=10.0.0.1] forged entry " + marker);
    }

    @Test
    void successfulLoginDoesNotLogTheTokenOrPassword(CapturedOutput output) throws Exception {
        String login = "quiet." + UUID.randomUUID();
        String password = "quiet-" + UUID.randomUUID();
        postJson("/register", credentials(login, password)).andExpect(status().isCreated());

        String token = json.readTree(postJson("/login", credentials(login, password)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).required("token").asText();

        assertThat(output.getAll()).doesNotContain(token).doesNotContain(password);
    }

    @Test
    void rejectsAPasswordLongerThanTheBcryptLimit() throws Exception {
        String password = "a".repeat(72);
        postJson("/register", credentials("long.password", password)).andExpect(status().isCreated());
        postJson("/login", credentials("long.password", password + "a")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"login\":\"ewa\"}", "{\"password\":\"12345678\"}",
            "{\"login\":\"ewa\",\"password\":12345678}"})
    void incompleteOrInvalidJsonGetsBadRequest(String body) throws Exception {
        postJson("/login", body).andExpect(status().isBadRequest());
    }

    @Test
    void protectedEndpointRequiresABearerToken() throws Exception {
        expectUnauthorizedProblem(mvc.perform(get("/test/principal")))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
    }

    @Test
    void rejectsAnExpiredToken() throws Exception {
        String expired = signedToken(encoder, TOKEN_ISSUER, Instant.now().minusSeconds(5));
        assertUnauthorized(expired);
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() throws Exception {
        var otherKey = KeyGenerator.getInstance("HmacSHA256").generateKey();
        JwtEncoder otherEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(otherKey));
        assertUnauthorized(signedToken(otherEncoder, TOKEN_ISSUER, Instant.now().plusSeconds(60)));
    }

    @Test
    void rejectsATokenFromAnotherIssuer() throws Exception {
        assertUnauthorized(signedToken(encoder, "urn:other-api", Instant.now().plusSeconds(60)));
    }

    private String signedToken(JwtEncoder signer, String issuer, Instant expiry) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(UUID.randomUUID().toString())
                .issuedAt(expiry.minusSeconds(3600))
                .expiresAt(expiry)
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return signer.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private void assertUnauthorized(String token) throws Exception {
        expectUnauthorizedProblem(mvc.perform(get("/test/principal").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer error=\"invalid_token\"")));
    }

    private static ResultActions expectUnauthorizedProblem(ResultActions result) throws Exception {
        return result.andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("A valid bearer token is required."))
                .andExpect(jsonPath("$.instance").value("/test/principal"));
    }

    private String credentials(String login, String password) throws Exception {
        return json.writeValueAsString(Map.of("login", login, "password", password));
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions postJsonFrom(String ip, String path, String body) throws Exception {
        return mvc.perform(post(path).with(request -> {
            request.setRemoteAddr(ip);
            return request;
        }).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
