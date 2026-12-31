package com.sudokode.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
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
class SystemPingIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void actuatorHealthReportsUpAgainstRealPostgresAndFlyway() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void systemPingGeneratesAndEchoesSafeRequestId() throws Exception {
        MvcResult generated = mockMvc.perform(get("/api/v1/system/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.service").value("sudokode-backend"))
                .andReturn();

        assertThat(generated.getResponse().getHeader(RequestIdFilter.HEADER_NAME))
                .isNotBlank();

        mockMvc.perform(get("/api/v1/system/ping").header(RequestIdFilter.HEADER_NAME, "req-walk-001"))
                .andExpect(status().isOk())
                .andExpect(header().string(RequestIdFilter.HEADER_NAME, "req-walk-001"));
    }

    @Test
    void unsafeRequestIdHeaderIsReplacedWithFreshUuid() throws Exception {
        String unsafeHeader = "bad id with spaces and " + "x".repeat(70);
        MvcResult result = mockMvc.perform(get("/api/v1/system/ping").header(RequestIdFilter.HEADER_NAME, unsafeHeader))
                .andExpect(status().isOk())
                .andReturn();

        String returnedId = result.getResponse().getHeader(RequestIdFilter.HEADER_NAME);
        assertThat(returnedId).isNotBlank().isNotEqualTo(unsafeHeader).hasSizeLessThanOrEqualTo(64);
    }

    @Test
    void unsupportedHttpMethodReturns405WithTypedEnvelope() throws Exception {
        mockMvc.perform(post("/api/v1/system/ping").header(RequestIdFilter.HEADER_NAME, "req-405-check"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.errorCode").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.requestId").value("req-405-check"));
    }

    @Test
    void unknownEndpointReturnsTypedErrorEnvelopeWithRequestIdWhenAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/does-not-exist")
                        .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString())))
                        .header(RequestIdFilter.HEADER_NAME, "req-404-check"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.requestId").value("req-404-check"))
                .andExpect(jsonPath("$.path").value("/api/v1/does-not-exist"));
    }

    @Test
    void unknownEndpointReturns401UnauthorizedWhenAnonymous() throws Exception {
        mockMvc.perform(get("/api/v1/does-not-exist").header(RequestIdFilter.HEADER_NAME, "req-401-check"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").value("req-401-check"))
                .andExpect(jsonPath("$.path").value("/api/v1/does-not-exist"));
    }
}
