package com.sudokode.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefreshTokenTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00Z");
    private static final Instant EXPIRES_AT = Instant.parse("2026-01-22T10:00:00Z");

    @Test
    void activeTokenTransitionsToRotatedAndRevoked() {
        RefreshToken token = RefreshToken.issue(
                UUID.randomUUID(), UUID.randomUUID(), "sha256-hash", UUID.randomUUID(), EXPIRES_AT, CREATED_AT);

        Instant checkTime = Instant.parse("2026-01-16T10:00:00Z");
        assertThat(token.isActiveAt(checkTime)).isTrue();
        assertThat(token.isRotated()).isFalse();
        assertThat(token.isRevoked()).isFalse();
        assertThat(token.isExpiredAt(checkTime)).isFalse();

        RefreshToken rotated = token.markRotated(checkTime);
        assertThat(rotated.isRotated()).isTrue();
        assertThat(rotated.rotatedAt()).isEqualTo(checkTime);
        assertThat(rotated.isActiveAt(checkTime)).isFalse();

        RefreshToken revoked = token.markRevoked(checkTime);
        assertThat(revoked.isRevoked()).isTrue();
        assertThat(revoked.revokedAt()).isEqualTo(checkTime);
        assertThat(revoked.isActiveAt(checkTime)).isFalse();
    }

    @Test
    void tokenIsExpiredAtOrAfterExpiryInstant() {
        RefreshToken token = RefreshToken.issue(
                UUID.randomUUID(), UUID.randomUUID(), "sha256-hash", UUID.randomUUID(), EXPIRES_AT, CREATED_AT);

        assertThat(token.isExpiredAt(EXPIRES_AT)).isTrue();
        assertThat(token.isActiveAt(EXPIRES_AT)).isFalse();
        assertThat(token.isExpiredAt(EXPIRES_AT.plusSeconds(1))).isTrue();
    }

    @Test
    void rejectsBlankTokenHash() {
        assertThatThrownBy(() -> RefreshToken.issue(
                        UUID.randomUUID(), UUID.randomUUID(), "   ", UUID.randomUUID(), EXPIRES_AT, CREATED_AT))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
