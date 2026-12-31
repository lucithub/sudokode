package com.sudokode.user.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sudokode.user.application.port.in.ProvisionOAuthUserCommand;
import com.sudokode.user.application.port.in.ProvisionOAuthUserUseCase;
import com.sudokode.user.application.port.in.ProvisionedSession;
import com.sudokode.user.application.port.out.AccessTokenIssuerPort;
import com.sudokode.user.domain.OAuthProvider;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class UserProfileIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProvisionOAuthUserUseCase provisionOAuthUserUseCase;

    @Autowired
    private AccessTokenIssuerPort accessTokenIssuer;

    @Test
    void patchMeUpdatesProfileIdempotentlyAndEnforcesValidationAndUniqueness() throws Exception {
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        String aliceHandle = "alice_" + uniqueSuffix;
        String bobHandle = "bob_" + uniqueSuffix;
        String aliceToken = provisionAndIssueToken(aliceHandle, "Alice One");
        provisionAndIssueToken(bobHandle, "Bob Two");

        // Unauthenticated -> 401 UNAUTHORIZED
        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Ghost\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));

        // Valid update
        String newHandle = "nova_" + uniqueSuffix;
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + newHandle + "\",\"displayName\":\"Alice Nova\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(newHandle))
                .andExpect(jsonPath("$.displayName").value("Alice Nova"));

        // Idempotent case-only update for same user
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + newHandle.toUpperCase() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(newHandle))
                .andExpect(jsonPath("$.displayName").value("Alice Nova"));

        // Reserved username -> 400 VALIDATION_ERROR
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        // Invalid username format -> 400 VALIDATION_ERROR
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"x!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));

        // Case-insensitive duplicate username -> 409 USERNAME_TAKEN
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + bobHandle.toUpperCase() + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("USERNAME_TAKEN"));

        // All-null body -> 400 VALIDATION_ERROR
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    private String provisionAndIssueToken(String handle, String displayName) {
        ProvisionedSession session = provisionOAuthUserUseCase.execute(
                new ProvisionOAuthUserCommand(OAuthProvider.GITHUB, "gh-" + UUID.randomUUID(), handle, displayName));
        return accessTokenIssuer.issue(session.user()).token();
    }
}
