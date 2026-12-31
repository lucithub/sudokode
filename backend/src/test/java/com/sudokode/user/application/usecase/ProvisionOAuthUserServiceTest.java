package com.sudokode.user.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.sudokode.user.application.port.in.ProvisionOAuthUserCommand;
import com.sudokode.user.application.port.in.ProvisionedSession;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.FakeRefreshTokenCrypto;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.InMemoryOAuthAccountRepository;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.InMemoryRefreshTokenRepository;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.InMemoryUserRepository;
import com.sudokode.user.domain.OAuthProvider;
import com.sudokode.user.domain.RefreshToken;
import com.sudokode.user.domain.User;
import com.sudokode.user.domain.UserDivision;
import com.sudokode.user.domain.Username;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProvisionOAuthUserServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-29T10:00:00Z");
    private static final long REFRESH_TTL_SECONDS = 604800L;

    private InMemoryUserRepository userRepository;
    private InMemoryOAuthAccountRepository oauthAccountRepository;
    private InMemoryRefreshTokenRepository refreshTokenRepository;
    private FakeRefreshTokenCrypto refreshTokenCrypto;
    private Deque<String> hexQueue;
    private ProvisionOAuthUserService service;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        oauthAccountRepository = new InMemoryOAuthAccountRepository();
        refreshTokenRepository = new InMemoryRefreshTokenRepository();
        refreshTokenCrypto = new FakeRefreshTokenCrypto();
        hexQueue = new ArrayDeque<>(List.of("a1b2", "c3d4", "e5f6"));
        service = new ProvisionOAuthUserService(
                userRepository,
                oauthAccountRepository,
                refreshTokenRepository,
                refreshTokenCrypto,
                Clock.fixed(NOW, ZoneOffset.UTC),
                REFRESH_TTL_SECONDS,
                () -> hexQueue.removeFirst());
    }

    @Test
    void provisionsNewUserWithSanitizedHandleAndPersistsHashedRefreshToken() {
        ProvisionedSession session = service.execute(
                new ProvisionOAuthUserCommand(OAuthProvider.GITHUB, "gh-42", "Ada_Lovelace", "Ada Lovelace"));

        User user = session.user();
        assertThat(user.username().value()).isEqualTo("ada_lovelace");
        assertThat(user.displayName()).isEqualTo("Ada Lovelace");
        assertThat(user.division()).isEqualTo(UserDivision.CANDIDATE);
        assertThat(user.rankPoints()).isZero();
        assertThat(user.createdAt()).isEqualTo(NOW);
        assertThat(session.refreshToken()).isEqualTo("opaque-token-1");
        assertThat(session.refreshExpiresAt()).isEqualTo(NOW.plusSeconds(REFRESH_TTL_SECONDS));

        RefreshToken storedToken =
                refreshTokenRepository.findByHash("sha256:opaque-token-1").orElseThrow();
        assertThat(storedToken.userId()).isEqualTo(user.id());
        assertThat(storedToken.isActiveAt(NOW.plusSeconds(10))).isTrue();
    }

    @Test
    void returnsExistingUserOnRepeatLoginWithoutCreatingDuplicateUser() {
        ProvisionedSession first = service.execute(
                new ProvisionOAuthUserCommand(OAuthProvider.GOOGLE, "sub-100", "Grace Hopper", "Grace Hopper"));
        ProvisionedSession second = service.execute(
                new ProvisionOAuthUserCommand(OAuthProvider.GOOGLE, "sub-100", "Other Handle", "Changed Name"));

        assertThat(second.user().id()).isEqualTo(first.user().id());
        assertThat(second.user().username().value()).isEqualTo("grace_hopper");
        assertThat(userRepository.size()).isEqualTo(1);
        assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());
        assertThat(refreshTokenRepository.count()).isEqualTo(2);
    }

    @Test
    void isolatesAccountsStrictlyAcrossProvidersEvenWithSameProviderUserId() {
        ProvisionedSession google = service.execute(
                new ProvisionOAuthUserCommand(OAuthProvider.GOOGLE, "shared-id", "solver_one", "Google User"));
        ProvisionedSession github = service.execute(
                new ProvisionOAuthUserCommand(OAuthProvider.GITHUB, "shared-id", "solver_one", "GitHub User"));

        assertThat(github.user().id()).isNotEqualTo(google.user().id());
        assertThat(userRepository.size()).isEqualTo(2);
        assertThat(google.user().username().value()).isEqualTo("solver_one");
        assertThat(github.user().username().value()).isEqualTo("solver_one_a1b2");
    }

    @Test
    void appendsHexSuffixWhenUsernameCollidesMultipleTimes() {
        userRepository.save(User.createNew(UUID.randomUUID(), Username.of("linus"), "First", NOW));
        userRepository.save(User.createNew(UUID.randomUUID(), Username.of("linus_a1b2"), "Second", NOW));

        ProvisionedSession session =
                service.execute(new ProvisionOAuthUserCommand(OAuthProvider.GITHUB, "gh-99", "linus", "Linus"));

        assertThat(session.user().username().value()).isEqualTo("linus_c3d4");
    }

    @Test
    void fallsBackToSolverPrefixForReservedOrInvalidSeedsAndSanitizesDisplayName() {
        String longName = "A".repeat(80);
        ProvisionedSession reserved =
                service.execute(new ProvisionOAuthUserCommand(OAuthProvider.GITHUB, "gh-admin", "admin", longName));
        ProvisionedSession blank =
                service.execute(new ProvisionOAuthUserCommand(OAuthProvider.GOOGLE, "g-blank", "!!", "   "));

        assertThat(reserved.user().username().value()).isEqualTo("solver_a1b2");
        assertThat(reserved.user().displayName()).hasSize(User.MAX_DISPLAY_NAME_LENGTH);
        assertThat(blank.user().username().value()).isEqualTo("solver_c3d4");
        assertThat(blank.user().displayName()).isEqualTo("solver_c3d4");
    }
}
