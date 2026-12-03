package com.example.notes.item.web;

import com.example.notes.auth.security.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ErrorResponseIT extends ItemHttpTestSupport {

    @Autowired private AccessTokenService tokens;

    @Test
    void unknownItemIsANotFoundProblem() throws Exception {
        Account caller = account();
        String id = UUID.randomUUID().toString();
        expectProblem(deleteItem(caller, id), 404, "Item not found.", "/items/" + id);
    }

    @Test
    void deniedEditIsAForbiddenProblemWithThePolicyMessage() throws Exception {
        Account owner = account();
        Account viewer = account();
        String id = create(owner, Map.of("title", "Read only")).required("id").asText();
        share(owner, id, viewer.id(), "VIEWER").andExpect(status().isCreated());

        ResultActions result = mvc.perform(patch("/items/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewer.token())
                .contentType(MediaType.APPLICATION_JSON).content("{\"version\":0,\"title\":\"Changed\"}"));
        expectProblem(result, 403, "Edit access is required for this item.", "/items/" + id);
    }

    @Test
    void sharingWithYourselfIsABadRequestProblem() throws Exception {
        Account owner = account();
        String id = create(owner, Map.of("title", "Mine")).required("id").asText();
        expectProblem(share(owner, id, owner.id(), "VIEWER"), 400,
                "The owner already has access to this item.", "/items/" + id + "/share");
    }

    @Test
    void invalidItemRequestIsABadRequestProblem() throws Exception {
        Account caller = account();
        expectProblem(postItem(caller, "{\"title\":\"\"}"), 400,
                "Title must contain text and fit within 255 characters.", "/items");
        expectProblem(postItem(caller, "{}"), 400, "Invalid request content.", "/items");
        expectProblem(postItem(caller, "{"), 400, "Failed to read request", "/items");
    }

    @Test
    void tokenForAMissingUserIsAnUnauthorizedProblemWithABearerChallenge() throws Exception {
        String token = tokens.issue(UUID.randomUUID()).token();
        ResultActions result = mvc.perform(post("/items").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Orphan\"}"));
        expectProblem(result, 401, "Unknown token subject.", "/items")
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE,
                        startsWith("Bearer error=\"invalid_token\", error_description=\"Unknown token subject.\"")));
    }

    private static ResultActions expectProblem(ResultActions result, int status, String detail, String instance)
            throws Exception {
        return result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").value(detail))
                .andExpect(jsonPath("$.instance").value(instance));
    }
}
