package com.sudokode.user.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.user.application.port.out.OAuthAccountRepositoryPort;
import com.sudokode.user.application.port.out.RefreshTokenRepositoryPort;
import com.sudokode.user.application.port.out.UserRepositoryPort;
import com.sudokode.user.domain.OAuthProvider;
import com.sudokode.user.domain.RefreshToken;
import com.sudokode.user.domain.User;
import com.sudokode.user.domain.Username;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Testcontainers
@Import({
    UserPersistenceAdapter.class,
    OAuthAccountPersistenceAdapter.class,
    RefreshTokenPersistenceAdapter.class,
    UserPersistenceMapperImpl.class
})
class UserPersistenceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private UserRepositoryPort userRepository;

    @Autowired
    private OAuthAccountRepositoryPort oauthAccountRepository;

    @Autowired
    private RefreshTokenRepositoryPort refreshTokenRepository;

    @Autowired
    private SpringDataUserRepository springDataUserRepository;

    @Autowired
    private SpringDataOAuthAccountRepository springDataOAuthAccountRepository;

    @Autowired
    private SpringDataRefreshTokenRepository springDataRefreshTokenRepository;

    @Test
    void savesAndFindsUserAndEnforcesCaseInsensitiveUsernameUniqueness() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        User user = User.createNew(UUID.randomUUID(), Username.of("ada_lovelace"), "Ada Lovelace", now);

        User saved = userRepository.save(user);
        springDataUserRepository.flush();

        assertThat(saved.id()).isEqualTo(user.id());
        assertThat(userRepository.findById(user.id())).contains(saved);
        assertThat(userRepository.existsByUsernameIgnoreCase("ADA_LOVELACE")).isTrue();
        assertThat(userRepository.findByUsernameIgnoreCase("ADA_LOVELACE")).contains(saved);

        User duplicate = User.createNew(UUID.randomUUID(), Username.of("ada_lovelace"), "Other Ada", now);
        assertThatThrownBy(() -> {
                    userRepository.save(duplicate);
                    springDataUserRepository.flush();
                })
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void savesOAuthAccountAndEnforcesProviderIdentityUniqueness() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        User firstUser =
                userRepository.save(User.createNew(UUID.randomUUID(), Username.of("user_one"), "User One", now));
        User secondUser =
                userRepository.save(User.createNew(UUID.randomUUID(), Username.of("user_two"), "User Two", now));
        springDataUserRepository.flush();

        oauthAccountRepository.save(UUID.randomUUID(), firstUser.id(), OAuthProvider.GITHUB, "gh-12345", now);
        springDataOAuthAccountRepository.flush();

        assertThat(oauthAccountRepository.findUserIdByProviderAndProviderUserId(OAuthProvider.GITHUB, "gh-12345"))
                .contains(firstUser.id());
        assertThat(oauthAccountRepository.findUserIdByProviderAndProviderUserId(OAuthProvider.GOOGLE, "gh-12345"))
                .isEmpty();

        assertThatThrownBy(() -> {
                    oauthAccountRepository.save(
                            UUID.randomUUID(), secondUser.id(), OAuthProvider.GITHUB, "gh-12345", now);
                    springDataOAuthAccountRepository.flush();
                })
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void locksRefreshTokenForUpdateAndRevokesFamily() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        User user =
                userRepository.save(User.createNew(UUID.randomUUID(), Username.of("token_user"), "Token User", now));
        springDataUserRepository.flush();

        UUID familyId = UUID.randomUUID();
        RefreshToken first = RefreshToken.issue(
                UUID.randomUUID(), user.id(), "hash-token-1", familyId, now.plus(7, ChronoUnit.DAYS), now);
        RefreshToken second = RefreshToken.issue(
                UUID.randomUUID(), user.id(), "hash-token-2", familyId, now.plus(7, ChronoUnit.DAYS), now);

        refreshTokenRepository.save(first);
        refreshTokenRepository.save(second);
        springDataRefreshTokenRepository.flush();

        Optional<RefreshToken> locked = refreshTokenRepository.findByTokenHashForUpdate("hash-token-1");
        assertThat(locked).isPresent();
        assertThat(locked.get().familyId()).isEqualTo(familyId);
        assertThat(locked.get().isActiveAt(now.plusSeconds(10))).isTrue();

        Instant revokedAt = now.plusSeconds(60);
        int revokedCount = refreshTokenRepository.revokeFamily(familyId, revokedAt);
        assertThat(revokedCount).isEqualTo(2);

        springDataRefreshTokenRepository.flush();
        RefreshToken reloaded =
                refreshTokenRepository.findByTokenHashForUpdate("hash-token-2").orElseThrow();
        assertThat(reloaded.isRevoked()).isTrue();
        assertThat(reloaded.revokedAt()).isEqualTo(revokedAt);
    }
}
