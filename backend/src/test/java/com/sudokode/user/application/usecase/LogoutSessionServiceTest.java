package com.sudokode.user.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.sudokode.user.application.usecase.InMemoryAuthFakes.FakeRefreshTokenCrypto;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.InMemoryRefreshTokenRepository;
import com.sudokode.user.domain.RefreshToken;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LogoutSessionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-29T10:00:00Z");

    private InMemoryRefreshTokenRepository refreshTokenRepository;
    private LogoutSessionService service;

    @BeforeEach
    void setUp() {
        refreshTokenRepository = new InMemoryRefreshTokenRepository();
        service = new LogoutSessionService(
                refreshTokenRepository, new FakeRefreshTokenCrypto(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void revokesEntireFamilyForMatchingRefreshCookie() {
        UUID familyId = UUID.randomUUID();
        UUID otherFamilyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        refreshTokenRepository.save(
                RefreshToken.issue(UUID.randomUUID(), userId, "sha256:tok-a", familyId, NOW.plusSeconds(3600), NOW));
        refreshTokenRepository.save(
                RefreshToken.issue(UUID.randomUUID(), userId, "sha256:tok-b", familyId, NOW.plusSeconds(3600), NOW));
        refreshTokenRepository.save(RefreshToken.issue(
                UUID.randomUUID(), userId, "sha256:tok-other", otherFamilyId, NOW.plusSeconds(3600), NOW));

        service.execute("tok-a");

        assertThat(refreshTokenRepository
                        .findByHash("sha256:tok-a")
                        .orElseThrow()
                        .revokedAt())
                .isEqualTo(NOW);
        assertThat(refreshTokenRepository
                        .findByHash("sha256:tok-b")
                        .orElseThrow()
                        .revokedAt())
                .isEqualTo(NOW);
        assertThat(refreshTokenRepository
                        .findByHash("sha256:tok-other")
                        .orElseThrow()
                        .isRevoked())
                .isFalse();
    }

    @Test
    void isSafeNoOpForMissingBlankOrUnknownToken() {
        assertThatCode(() -> service.execute(null)).doesNotThrowAnyException();
        assertThatCode(() -> service.execute("   ")).doesNotThrowAnyException();
        assertThatCode(() -> service.execute("nonexistent")).doesNotThrowAnyException();
    }
}
