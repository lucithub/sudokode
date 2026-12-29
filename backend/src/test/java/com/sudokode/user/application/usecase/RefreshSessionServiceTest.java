package com.sudokode.user.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.sudokode.user.application.port.in.RefreshOutcome;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.FakeAccessTokenIssuer;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.FakeRefreshTokenCrypto;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.InMemoryRefreshTokenRepository;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.InMemoryUserRepository;
import com.sudokode.user.domain.RefreshToken;
import com.sudokode.user.domain.User;
import com.sudokode.user.domain.Username;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RefreshSessionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-29T10:00:00Z");
    private static final long REFRESH_TTL_SECONDS = 604800L;

    private InMemoryUserRepository userRepository;
    private InMemoryRefreshTokenRepository refreshTokenRepository;
    private FakeRefreshTokenCrypto refreshTokenCrypto;
    private FakeAccessTokenIssuer accessTokenIssuer;
    private RefreshSessionService service;
    private User user;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        refreshTokenRepository = new InMemoryRefreshTokenRepository();
        refreshTokenCrypto = new FakeRefreshTokenCrypto();
        accessTokenIssuer = new FakeAccessTokenIssuer();
        service = new RefreshSessionService(
                userRepository,
                refreshTokenRepository,
                refreshTokenCrypto,
                accessTokenIssuer,
                Clock.fixed(NOW, ZoneOffset.UTC),
                REFRESH_TTL_SECONDS);
        user = userRepository.save(User.createNew(UUID.randomUUID(), Username.of("ada_lovelace"), "Ada", NOW));
    }

    @Test
    void rotatesActiveRefreshTokenAndIssuesAccessTokenInSameFamily() {
        UUID familyId = UUID.randomUUID();
        refreshTokenRepository.save(RefreshToken.issue(
                UUID.randomUUID(), user.id(), "sha256:raw-initial", familyId, NOW.plusSeconds(3600), NOW));

        RefreshOutcome outcome = service.execute("raw-initial");

        assertThat(outcome).isInstanceOf(RefreshOutcome.Rotated.class);
        RefreshOutcome.Rotated rotated = (RefreshOutcome.Rotated) outcome;
        assertThat(rotated.user().id()).isEqualTo(user.id());
        assertThat(rotated.accessToken()).isEqualTo("jwt-for-" + user.id() + "-ada_lovelace");
        assertThat(rotated.accessTokenExpiresInSeconds()).isEqualTo(900L);
        assertThat(rotated.refreshToken()).isEqualTo("opaque-token-1");
        assertThat(rotated.refreshExpiresAt()).isEqualTo(NOW.plusSeconds(REFRESH_TTL_SECONDS));

        RefreshToken oldToken =
                refreshTokenRepository.findByHash("sha256:raw-initial").orElseThrow();
        assertThat(oldToken.isRotated()).isTrue();
        assertThat(oldToken.rotatedAt()).isEqualTo(NOW);

        RefreshToken childToken =
                refreshTokenRepository.findByHash("sha256:opaque-token-1").orElseThrow();
        assertThat(childToken.familyId()).isEqualTo(familyId);
        assertThat(childToken.isActiveAt(NOW.plusSeconds(10))).isTrue();
    }

    @Test
    void revokesEntireFamilyAndReturnsInvalidWithoutThrowingOnReplay() {
        UUID familyId = UUID.randomUUID();
        refreshTokenRepository.save(RefreshToken.issue(
                UUID.randomUUID(), user.id(), "sha256:raw-initial", familyId, NOW.plusSeconds(3600), NOW));

        RefreshOutcome.Rotated rotated = (RefreshOutcome.Rotated) service.execute("raw-initial");

        RefreshOutcome replay = service.execute("raw-initial");

        assertThat(replay).isInstanceOf(RefreshOutcome.Invalid.class);
        assertThat(refreshTokenRepository
                        .findByHash("sha256:raw-initial")
                        .orElseThrow()
                        .isRevoked())
                .isTrue();
        assertThat(refreshTokenRepository
                        .findByHash("sha256:" + rotated.refreshToken())
                        .orElseThrow()
                        .isRevoked())
                .isTrue();

        RefreshOutcome successorAttempt = service.execute(rotated.refreshToken());
        assertThat(successorAttempt).isInstanceOf(RefreshOutcome.Invalid.class);
    }

    @Test
    void returnsInvalidForMissingUnknownExpiredOrRevokedTokens() {
        assertThat(service.execute(null)).isInstanceOf(RefreshOutcome.Invalid.class);
        assertThat(service.execute("   ")).isInstanceOf(RefreshOutcome.Invalid.class);
        assertThat(service.execute("unknown")).isInstanceOf(RefreshOutcome.Invalid.class);

        UUID familyId = UUID.randomUUID();
        refreshTokenRepository.save(RefreshToken.issue(
                UUID.randomUUID(), user.id(), "sha256:expired", familyId, NOW.minusSeconds(1), NOW.minusSeconds(60)));
        refreshTokenRepository.save(
                RefreshToken.issue(UUID.randomUUID(), user.id(), "sha256:revoked", familyId, NOW.plusSeconds(3600), NOW)
                        .markRevoked(NOW.minusSeconds(5)));

        assertThat(service.execute("expired")).isInstanceOf(RefreshOutcome.Invalid.class);
        assertThat(service.execute("revoked")).isInstanceOf(RefreshOutcome.Invalid.class);
    }

    @Test
    void revokesFamilyAndReturnsInvalidWhenTokenUserNoLongerExists() {
        UUID ghostUserId = UUID.randomUUID();
        UUID familyId = UUID.randomUUID();
        refreshTokenRepository.save(RefreshToken.issue(
                UUID.randomUUID(), ghostUserId, "sha256:ghost", familyId, NOW.plusSeconds(3600), NOW));

        RefreshOutcome outcome = service.execute("ghost");

        assertThat(outcome).isInstanceOf(RefreshOutcome.Invalid.class);
        assertThat(refreshTokenRepository
                        .findByHash("sha256:ghost")
                        .orElseThrow()
                        .isRevoked())
                .isTrue();
    }
}
