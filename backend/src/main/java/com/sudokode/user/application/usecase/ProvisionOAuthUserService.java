package com.sudokode.user.application.usecase;

import com.sudokode.shared.error.DomainException;
import com.sudokode.shared.error.ErrorCode;
import com.sudokode.user.application.port.in.ProvisionOAuthUserCommand;
import com.sudokode.user.application.port.in.ProvisionOAuthUserUseCase;
import com.sudokode.user.application.port.in.ProvisionedSession;
import com.sudokode.user.application.port.out.OAuthAccountRepositoryPort;
import com.sudokode.user.application.port.out.RefreshTokenCryptoPort;
import com.sudokode.user.application.port.out.RefreshTokenRepositoryPort;
import com.sudokode.user.application.port.out.UserRepositoryPort;
import com.sudokode.user.application.usecase.RefreshTokenIssuer.IssuedRefreshToken;
import com.sudokode.user.domain.User;
import com.sudokode.user.domain.Username;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProvisionOAuthUserService implements ProvisionOAuthUserUseCase {

    private static final int MAX_COLLISION_ATTEMPTS = 10;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepositoryPort userRepository;
    private final OAuthAccountRepositoryPort oauthAccountRepository;
    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final RefreshTokenCryptoPort refreshTokenCrypto;
    private final Clock clock;
    private final long refreshTokenTtlSeconds;
    private final Supplier<String> fourHexSupplier;

    @Autowired
    public ProvisionOAuthUserService(
            UserRepositoryPort userRepository,
            OAuthAccountRepositoryPort oauthAccountRepository,
            RefreshTokenRepositoryPort refreshTokenRepository,
            RefreshTokenCryptoPort refreshTokenCrypto,
            Clock clock,
            @Value("${sudokode.security.jwt.refresh-token-ttl-seconds:604800}") long refreshTokenTtlSeconds) {
        this(
                userRepository,
                oauthAccountRepository,
                refreshTokenRepository,
                refreshTokenCrypto,
                clock,
                refreshTokenTtlSeconds,
                ProvisionOAuthUserService::randomFourHex);
    }

    ProvisionOAuthUserService(
            UserRepositoryPort userRepository,
            OAuthAccountRepositoryPort oauthAccountRepository,
            RefreshTokenRepositoryPort refreshTokenRepository,
            RefreshTokenCryptoPort refreshTokenCrypto,
            Clock clock,
            long refreshTokenTtlSeconds,
            Supplier<String> fourHexSupplier) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.oauthAccountRepository = Objects.requireNonNull(oauthAccountRepository);
        this.refreshTokenRepository = Objects.requireNonNull(refreshTokenRepository);
        this.refreshTokenCrypto = Objects.requireNonNull(refreshTokenCrypto);
        this.clock = Objects.requireNonNull(clock);
        this.refreshTokenTtlSeconds = RefreshTokenIssuer.requirePositiveTtl(refreshTokenTtlSeconds);
        this.fourHexSupplier = Objects.requireNonNull(fourHexSupplier);
    }

    @Override
    public ProvisionedSession execute(ProvisionOAuthUserCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Instant now = clock.instant();

        Optional<UUID> existingUserId = oauthAccountRepository.findUserIdByProviderAndProviderUserId(
                command.provider(), command.providerUserId());

        User user = existingUserId
                .map(id -> userRepository
                        .findById(id)
                        .orElseThrow(
                                () -> new DomainException(ErrorCode.INTERNAL_ERROR, "Linked user account not found")))
                .orElseGet(() -> createNewOAuthUser(command, now));

        IssuedRefreshToken issued = RefreshTokenIssuer.issueAndSave(
                refreshTokenRepository, refreshTokenCrypto, user.id(), UUID.randomUUID(), now, refreshTokenTtlSeconds);
        return new ProvisionedSession(user, issued.rawToken(), issued.expiresAt());
    }

    private User createNewOAuthUser(ProvisionOAuthUserCommand command, Instant now) {
        Username username = allocateUniqueUsername(command.preferredUsername());
        String displayName = sanitizeDisplayName(command.displayName(), username);
        User created = userRepository.save(User.createNew(UUID.randomUUID(), username, displayName, now));
        oauthAccountRepository.save(UUID.randomUUID(), created.id(), command.provider(), command.providerUserId(), now);
        return created;
    }

    private Username allocateUniqueUsername(String preferredUsername) {
        Username base = Username.fromSeed(preferredUsername, fourHexSupplier);
        if (!userRepository.existsByUsernameIgnoreCase(base.value())) {
            return base;
        }
        for (int attempt = 0; attempt < MAX_COLLISION_ATTEMPTS; attempt++) {
            Username candidate = base.withCollisionSuffix(fourHexSupplier.get());
            if (!userRepository.existsByUsernameIgnoreCase(candidate.value())) {
                return candidate;
            }
        }
        for (int attempt = 0; attempt < MAX_COLLISION_ATTEMPTS; attempt++) {
            Username fallback = Username.fallback(fourHexSupplier.get());
            if (!userRepository.existsByUsernameIgnoreCase(fallback.value())) {
                return fallback;
            }
        }
        throw new IllegalStateException("Unable to allocate a unique username");
    }

    private String sanitizeDisplayName(String rawDisplayName, Username fallbackUsername) {
        if (rawDisplayName == null || rawDisplayName.isBlank()) {
            return fallbackUsername.value();
        }
        String trimmed = rawDisplayName.trim();
        if (trimmed.length() > User.MAX_DISPLAY_NAME_LENGTH) {
            trimmed = trimmed.substring(0, User.MAX_DISPLAY_NAME_LENGTH).trim();
        }
        return trimmed.isEmpty() ? fallbackUsername.value() : trimmed;
    }

    private static String randomFourHex() {
        return String.format("%04x", SECURE_RANDOM.nextInt(0x10000));
    }
}
