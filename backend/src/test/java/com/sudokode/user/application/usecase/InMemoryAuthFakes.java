package com.sudokode.user.application.usecase;

import com.sudokode.user.application.port.out.AccessTokenIssuerPort;
import com.sudokode.user.application.port.out.OAuthAccountRepositoryPort;
import com.sudokode.user.application.port.out.RefreshTokenCryptoPort;
import com.sudokode.user.application.port.out.RefreshTokenRepositoryPort;
import com.sudokode.user.application.port.out.UserRepositoryPort;
import com.sudokode.user.domain.OAuthProvider;
import com.sudokode.user.domain.RefreshToken;
import com.sudokode.user.domain.User;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

final class InMemoryAuthFakes {

    private InMemoryAuthFakes() {}

    static final class InMemoryUserRepository implements UserRepositoryPort {
        private final Map<UUID, User> byId = new LinkedHashMap<>();

        @Override
        public User save(User user) {
            byId.put(user.id(), user);
            return user;
        }

        @Override
        public Optional<User> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Optional<User> findByUsernameIgnoreCase(String username) {
            String target = username.toLowerCase(Locale.ROOT);
            return byId.values().stream()
                    .filter(u -> u.username().value().equals(target))
                    .findFirst();
        }

        @Override
        public boolean existsByUsernameIgnoreCase(String username) {
            return findByUsernameIgnoreCase(username).isPresent();
        }

        int size() {
            return byId.size();
        }
    }

    static final class InMemoryOAuthAccountRepository implements OAuthAccountRepositoryPort {
        private record ProviderKey(OAuthProvider provider, String providerUserId) {}

        private final Map<ProviderKey, UUID> links = new LinkedHashMap<>();

        @Override
        public void save(UUID id, UUID userId, OAuthProvider provider, String providerUserId, Instant createdAt) {
            ProviderKey key = new ProviderKey(provider, providerUserId);
            if (links.containsKey(key)) {
                throw new IllegalStateException("Duplicate OAuth account link: " + key);
            }
            links.put(key, userId);
        }

        @Override
        public Optional<UUID> findUserIdByProviderAndProviderUserId(OAuthProvider provider, String providerUserId) {
            return Optional.ofNullable(links.get(new ProviderKey(provider, providerUserId)));
        }
    }

    static final class InMemoryRefreshTokenRepository implements RefreshTokenRepositoryPort {
        private final Map<UUID, RefreshToken> byId = new LinkedHashMap<>();

        @Override
        public RefreshToken save(RefreshToken refreshToken) {
            byId.put(refreshToken.id(), refreshToken);
            return refreshToken;
        }

        @Override
        public Optional<RefreshToken> findByTokenHashForUpdate(String tokenHash) {
            return byId.values().stream()
                    .filter(t -> t.tokenHash().equals(tokenHash))
                    .findFirst();
        }

        @Override
        public int revokeFamily(UUID familyId, Instant revokedAt) {
            int updated = 0;
            for (Map.Entry<UUID, RefreshToken> entry : byId.entrySet()) {
                RefreshToken token = entry.getValue();
                if (token.familyId().equals(familyId) && !token.isRevoked()) {
                    entry.setValue(token.markRevoked(revokedAt));
                    updated++;
                }
            }
            return updated;
        }

        Optional<RefreshToken> findByHash(String tokenHash) {
            return findByTokenHashForUpdate(tokenHash);
        }

        int count() {
            return byId.size();
        }
    }

    static final class FakeRefreshTokenCrypto implements RefreshTokenCryptoPort {
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public String generateOpaqueToken() {
            return "opaque-token-" + seq.getAndIncrement();
        }

        @Override
        public String sha256Hex(String rawToken) {
            return "sha256:" + rawToken;
        }
    }

    static final class FakeAccessTokenIssuer implements AccessTokenIssuerPort {
        @Override
        public IssuedAccessToken issue(User user) {
            return new IssuedAccessToken(
                    "jwt-for-" + user.id() + "-" + user.username().value(), 900L);
        }
    }
}
