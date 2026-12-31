package com.sudokode.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.github.bucket4j.TimeMeter;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class UserRateLimitFilterTest {

    @Test
    void populatesAndCleansMdcUserIdAndRefillsDeterministically() throws Exception {
        AtomicLong nanos = new AtomicLong(1_000_000_000L);
        TimeMeter timeMeter = new TimeMeter() {
            @Override
            public long currentTimeNanos() {
                return nanos.get();
            }

            @Override
            public boolean isWallClockBased() {
                return false;
            }
        };

        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-29T12:00:00Z"), ZoneOffset.UTC);
        UserRateLimitFilter filter = new UserRateLimitFilter(1, objectMapper, fixedClock, timeMeter);

        UUID userId = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "HS256")
                .subject(userId.toString())
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));

        try {
            AtomicReference<String> observedMdcUserId = new AtomicReference<>();
            MockHttpServletResponse first = new MockHttpServletResponse();
            filter.doFilter(
                    new MockHttpServletRequest("GET", "/api/v1/auth/me"),
                    first,
                    (req, res) -> observedMdcUserId.set(MDC.get(UserRateLimitFilter.USER_ID_MDC_KEY)));

            assertThat(first.getStatus()).isEqualTo(200);
            assertThat(observedMdcUserId.get()).isEqualTo(userId.toString());
            assertThat(MDC.get(UserRateLimitFilter.USER_ID_MDC_KEY)).isNull();

            MockHttpServletResponse second = new MockHttpServletResponse();
            filter.doFilter(new MockHttpServletRequest("GET", "/api/v1/auth/me"), second, new MockFilterChain());
            assertThat(second.getStatus()).isEqualTo(429);
            assertThat(MDC.get(UserRateLimitFilter.USER_ID_MDC_KEY)).isNull();

            nanos.addAndGet(Duration.ofMinutes(1).toNanos());
            MockHttpServletResponse third = new MockHttpServletResponse();
            filter.doFilter(new MockHttpServletRequest("GET", "/api/v1/auth/me"), third, new MockFilterChain());
            assertThat(third.getStatus()).isEqualTo(200);
        } finally {
            SecurityContextHolder.clearContext();
            MDC.clear();
        }
    }
}
