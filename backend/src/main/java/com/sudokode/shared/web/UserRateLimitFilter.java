package com.sudokode.shared.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.sudokode.shared.error.ErrorCode;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.TimeMeter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

public class UserRateLimitFilter extends OncePerRequestFilter {

    public static final String USER_ID_MDC_KEY = "userId";
    private static final Duration BUCKET_EXPIRE_AFTER_ACCESS = Duration.ofMinutes(15);
    private static final Duration REFILL_PERIOD = Duration.ofMinutes(1);
    private static final long MAX_BUCKETS = 100_000L;
    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private final int requestsPerMinute;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final TimeMeter timeMeter;
    private final Cache<UUID, Bucket> buckets;

    public UserRateLimitFilter(int requestsPerMinute, ObjectMapper objectMapper, Clock clock, TimeMeter timeMeter) {
        if (requestsPerMinute <= 0) {
            throw new IllegalArgumentException("requestsPerMinute must be > 0");
        }
        this.requestsPerMinute = requestsPerMinute;
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.timeMeter = Objects.requireNonNull(timeMeter, "timeMeter must not be null");
        this.buckets = Caffeine.newBuilder()
                .maximumSize(MAX_BUCKETS)
                .expireAfterAccess(BUCKET_EXPIRE_AFTER_ACCESS)
                .build();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Optional<UUID> userIdOpt = extractAuthenticatedUserId();
        if (userIdOpt.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        UUID userId = userIdOpt.get();
        MDC.put(USER_ID_MDC_KEY, userId.toString());
        try {
            Bucket bucket = buckets.get(userId, ignored -> createBucket());
            ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
            if (!probe.isConsumed()) {
                long retryAfterSeconds = nanosToRetryAfterSeconds(probe.getNanosToWaitForRefill());
                response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
                ApiErrorResponseWriter.write(
                        objectMapper,
                        clock,
                        request,
                        response,
                        HttpStatus.TOO_MANY_REQUESTS.value(),
                        ErrorCode.RATE_LIMIT_EXCEEDED,
                        "Rate limit exceeded. Retry later.");
                return;
            }
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(USER_ID_MDC_KEY);
        }
    }

    private Bucket createBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(requestsPerMinute)
                .refillIntervally(requestsPerMinute, REFILL_PERIOD)
                .build();
        return Bucket.builder()
                .withCustomTimePrecision(timeMeter)
                .addLimit(limit)
                .build();
    }

    private Optional<UUID> extractAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuth) || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        String subject = jwtAuth.getToken().getSubject();
        if (subject == null || subject.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(subject));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private static long nanosToRetryAfterSeconds(long nanosToWait) {
        if (nanosToWait <= 0L) {
            return 1L;
        }
        long seconds = TimeUnit.NANOSECONDS.toSeconds(nanosToWait);
        return nanosToWait % NANOS_PER_SECOND == 0L ? Math.max(1L, seconds) : seconds + 1L;
    }
}
