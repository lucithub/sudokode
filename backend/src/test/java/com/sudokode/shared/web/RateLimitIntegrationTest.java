package com.sudokode.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sudokode.user.application.port.in.ProvisionOAuthUserCommand;
import com.sudokode.user.application.port.in.ProvisionOAuthUserUseCase;
import com.sudokode.user.application.port.in.ProvisionedSession;
import com.sudokode.user.domain.OAuthProvider;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class RateLimitIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProvisionOAuthUserUseCase provisionOAuthUserUseCase;

    @Test
    void authenticatedUserIsThrottledOn61stRequestWith429AndIndependentPerUserBucket() throws Exception {
        ProvisionedSession userOne = provisionOAuthUserUseCase.execute(new ProvisionOAuthUserCommand(
                OAuthProvider.GOOGLE, "rl-1-" + UUID.randomUUID(), "rate_one", "Rate One"));
        ProvisionedSession userTwo = provisionOAuthUserUseCase.execute(new ProvisionOAuthUserCommand(
                OAuthProvider.GOOGLE, "rl-2-" + UUID.randomUUID(), "rate_two", "Rate Two"));

        UUID userOneId = userOne.user().id();
        UUID userTwoId = userTwo.user().id();

        for (int i = 1; i <= 60; i++) {
            mockMvc.perform(get("/api/v1/auth/me").with(jwt().jwt(j -> j.subject(userOneId.toString()))))
                    .andExpect(status().isOk());
        }

        // MDC userId must be cleaned up after request completes
        assertThat(MDC.get(UserRateLimitFilter.USER_ID_MDC_KEY)).isNull();

        MvcResult throttled = mockMvc.perform(get("/api/v1/auth/me")
                        .header(RequestIdFilter.HEADER_NAME, "req-429-check")
                        .with(jwt().jwt(j -> j.subject(userOneId.toString()))))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.errorCode").value("RATE_LIMIT_EXCEEDED"))
                .andExpect(jsonPath("$.requestId").value("req-429-check"))
                .andReturn();

        String retryAfter = throttled.getResponse().getHeader(HttpHeaders.RETRY_AFTER);
        assertThat(retryAfter).isNotBlank();
        assertThat(Long.parseLong(retryAfter)).isPositive();

        // Separate userId has an independent bucket
        mockMvc.perform(get("/api/v1/auth/me").with(jwt().jwt(j -> j.subject(userTwoId.toString()))))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousPublicEndpointBypassesPerUserRateLimiting() throws Exception {
        for (int i = 1; i <= 65; i++) {
            mockMvc.perform(get("/api/v1/system/ping")).andExpect(status().isOk());
        }
    }
}
