package com.sudokode.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;

class ApiAccessDeniedHandlerTest {

    @Test
    void writes403ForbiddenApiErrorResponseEnvelopeWithRequestId() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-29T12:00:00Z"), ZoneOffset.UTC);
        ApiAccessDeniedHandler handler = new ApiAccessDeniedHandler(objectMapper, fixedClock);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/admin/secret");
        MockHttpServletResponse response = new MockHttpServletResponse();

        MDC.put(RequestIdFilter.MDC_KEY, "req-403-check");
        try {
            handler.handle(request, response, new AccessDeniedException("Denied"));
        } finally {
            MDC.remove(RequestIdFilter.MDC_KEY);
        }

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_JSON_VALUE);

        JsonNode body = objectMapper.readTree(response.getContentAsString());
        assertThat(body.get("status").asInt()).isEqualTo(403);
        assertThat(body.get("errorCode").asText()).isEqualTo("FORBIDDEN");
        assertThat(body.get("path").asText()).isEqualTo("/api/v1/admin/secret");
        assertThat(body.get("requestId").asText()).isEqualTo("req-403-check");
        assertThat(body.get("timestamp").asText()).isNotBlank();
    }
}
