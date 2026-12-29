package com.sudokode.user.application.usecase;

import com.sudokode.user.application.port.out.RefreshTokenCryptoPort;
import com.sudokode.user.application.port.out.RefreshTokenRepositoryPort;
import com.sudokode.user.domain.RefreshToken;
import java.time.Instant;
import java.util.UUID;

final class RefreshTokenIssuer {

    private RefreshTokenIssuer() {}

    record IssuedRefreshToken(String rawToken, Instant expiresAt) {}

    static long requirePositiveTtl(long ttlSeconds) {
        if (ttlSeconds <= 0) {
            throw new IllegalArgumentException("refreshTokenTtlSeconds must be > 0");
        }
        return ttlSeconds;
    }

    static IssuedRefreshToken issueAndSave(
            RefreshTokenRepositoryPort repository,
            RefreshTokenCryptoPort crypto,
            UUID userId,
            UUID familyId,
            Instant now,
            long ttlSeconds) {
        String rawToken = crypto.generateOpaqueToken();
        String tokenHash = crypto.sha256Hex(rawToken);
        Instant expiresAt = now.plusSeconds(ttlSeconds);
        repository.save(RefreshToken.issue(UUID.randomUUID(), userId, tokenHash, familyId, expiresAt, now));
        return new IssuedRefreshToken(rawToken, expiresAt);
    }
}
