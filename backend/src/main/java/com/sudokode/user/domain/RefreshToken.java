package com.sudokode.user.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record RefreshToken(
        UUID id,
        UUID userId,
        String tokenHash,
        UUID familyId,
        Instant expiresAt,
        Instant rotatedAt,
        Instant revokedAt,
        Instant createdAt) {

    public RefreshToken {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        if (tokenHash == null || tokenHash.isBlank()) {
            throw new IllegalArgumentException("tokenHash must not be blank");
        }
        Objects.requireNonNull(familyId, "familyId must not be null");
        Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public static RefreshToken issue(
            UUID id, UUID userId, String tokenHash, UUID familyId, Instant expiresAt, Instant createdAt) {
        return new RefreshToken(id, userId, tokenHash, familyId, expiresAt, null, null, createdAt);
    }

    public boolean isExpiredAt(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return !expiresAt.isAfter(now);
    }

    public boolean isRotated() {
        return rotatedAt != null;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isActiveAt(Instant now) {
        return !isRevoked() && !isRotated() && !isExpiredAt(now);
    }

    public RefreshToken markRotated(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new RefreshToken(id, userId, tokenHash, familyId, expiresAt, now, revokedAt, createdAt);
    }

    public RefreshToken markRevoked(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new RefreshToken(id, userId, tokenHash, familyId, expiresAt, rotatedAt, now, createdAt);
    }
}
