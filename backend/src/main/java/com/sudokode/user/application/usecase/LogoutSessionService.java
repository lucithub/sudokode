package com.sudokode.user.application.usecase;

import com.sudokode.user.application.port.in.LogoutSessionUseCase;
import com.sudokode.user.application.port.out.RefreshTokenCryptoPort;
import com.sudokode.user.application.port.out.RefreshTokenRepositoryPort;
import java.time.Clock;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LogoutSessionService implements LogoutSessionUseCase {

    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final RefreshTokenCryptoPort refreshTokenCrypto;
    private final Clock clock;

    public LogoutSessionService(
            RefreshTokenRepositoryPort refreshTokenRepository, RefreshTokenCryptoPort refreshTokenCrypto, Clock clock) {
        this.refreshTokenRepository = Objects.requireNonNull(refreshTokenRepository);
        this.refreshTokenCrypto = Objects.requireNonNull(refreshTokenCrypto);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = refreshTokenCrypto.sha256Hex(rawRefreshToken);
        refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .ifPresent(token -> refreshTokenRepository.revokeFamily(token.familyId(), clock.instant()));
    }
}
