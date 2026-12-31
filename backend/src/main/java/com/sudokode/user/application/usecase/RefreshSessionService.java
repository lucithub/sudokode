package com.sudokode.user.application.usecase;

import com.sudokode.user.application.port.in.RefreshOutcome;
import com.sudokode.user.application.port.in.RefreshSessionUseCase;
import com.sudokode.user.application.port.out.AccessTokenIssuerPort;
import com.sudokode.user.application.port.out.AccessTokenIssuerPort.IssuedAccessToken;
import com.sudokode.user.application.port.out.RefreshTokenCryptoPort;
import com.sudokode.user.application.port.out.RefreshTokenRepositoryPort;
import com.sudokode.user.application.port.out.UserRepositoryPort;
import com.sudokode.user.application.usecase.RefreshTokenIssuer.IssuedRefreshToken;
import com.sudokode.user.domain.RefreshToken;
import com.sudokode.user.domain.User;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RefreshSessionService implements RefreshSessionUseCase {

    private final UserRepositoryPort userRepository;
    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final RefreshTokenCryptoPort refreshTokenCrypto;
    private final AccessTokenIssuerPort accessTokenIssuer;
    private final Clock clock;
    private final long refreshTokenTtlSeconds;

    public RefreshSessionService(
            UserRepositoryPort userRepository,
            RefreshTokenRepositoryPort refreshTokenRepository,
            RefreshTokenCryptoPort refreshTokenCrypto,
            AccessTokenIssuerPort accessTokenIssuer,
            Clock clock,
            @Value("${sudokode.security.jwt.refresh-token-ttl-seconds:604800}") long refreshTokenTtlSeconds) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.refreshTokenRepository = Objects.requireNonNull(refreshTokenRepository);
        this.refreshTokenCrypto = Objects.requireNonNull(refreshTokenCrypto);
        this.accessTokenIssuer = Objects.requireNonNull(accessTokenIssuer);
        this.clock = Objects.requireNonNull(clock);
        this.refreshTokenTtlSeconds = RefreshTokenIssuer.requirePositiveTtl(refreshTokenTtlSeconds);
    }

    @Override
    public RefreshOutcome execute(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return new RefreshOutcome.Invalid("Missing refresh token");
        }

        Instant now = clock.instant();
        String tokenHash = refreshTokenCrypto.sha256Hex(rawRefreshToken);
        Optional<RefreshToken> found = refreshTokenRepository.findByTokenHashForUpdate(tokenHash);
        if (found.isEmpty()) {
            return new RefreshOutcome.Invalid("Unknown refresh token");
        }

        RefreshToken current = found.get();
        if (current.isRevoked()) {
            return new RefreshOutcome.Invalid("Refresh token revoked");
        }
        if (current.isRotated()) {
            // Return sealed outcome instead of throwing so @Transactional commits family revocation.
            refreshTokenRepository.revokeFamily(current.familyId(), now);
            return new RefreshOutcome.Invalid("Refresh token replay detected");
        }
        if (current.isExpiredAt(now)) {
            return new RefreshOutcome.Invalid("Refresh token expired");
        }

        Optional<User> userOpt = userRepository.findById(current.userId());
        if (userOpt.isEmpty()) {
            refreshTokenRepository.revokeFamily(current.familyId(), now);
            return new RefreshOutcome.Invalid("User account not found");
        }

        User user = userOpt.get();
        refreshTokenRepository.save(current.markRotated(now));

        IssuedRefreshToken nextRefresh = RefreshTokenIssuer.issueAndSave(
                refreshTokenRepository, refreshTokenCrypto, user.id(), current.familyId(), now, refreshTokenTtlSeconds);

        IssuedAccessToken issuedAccessToken = accessTokenIssuer.issue(user);
        return new RefreshOutcome.Rotated(
                user,
                issuedAccessToken.token(),
                issuedAccessToken.expiresInSeconds(),
                nextRefresh.rawToken(),
                nextRefresh.expiresAt());
    }
}
