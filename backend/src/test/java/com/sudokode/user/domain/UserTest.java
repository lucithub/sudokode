package com.sudokode.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00Z");

    @Test
    void createNewInitializesDefaultProgressionFields() {
        UUID id = UUID.randomUUID();
        User user = User.createNew(id, Username.of("ada_99"), "Ada Lovelace", CREATED_AT);

        assertThat(user.id()).isEqualTo(id);
        assertThat(user.username()).isEqualTo(Username.of("ada_99"));
        assertThat(user.displayName()).isEqualTo("Ada Lovelace");
        assertThat(user.division()).isEqualTo(UserDivision.CANDIDATE);
        assertThat(user.rankPoints()).isZero();
        assertThat(user.currentStreak()).isZero();
        assertThat(user.longestStreak()).isZero();
        assertThat(user.lastActiveDate()).isNull();
        assertThat(user.createdAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void withProfileReturnsUpdatedCopyWithoutMutatingOriginal() {
        User original = User.createNew(UUID.randomUUID(), Username.of("ada_99"), "Ada", CREATED_AT);

        User updated = original.withProfile(Username.of("grace_hopper"), "  Grace Hopper  ");

        assertThat(updated.username()).isEqualTo(Username.of("grace_hopper"));
        assertThat(updated.displayName()).isEqualTo("Grace Hopper");
        assertThat(updated.id()).isEqualTo(original.id());
        assertThat(original.username()).isEqualTo(Username.of("ada_99"));
        assertThat(original.displayName()).isEqualTo("Ada");
    }

    @Test
    void rejectsInvalidDisplayNameOrNegativeStats() {
        UUID id = UUID.randomUUID();
        Username username = Username.of("ada_99");

        assertThatThrownBy(() -> User.createNew(id, username, "   ", CREATED_AT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> User.createNew(id, username, "a".repeat(51), CREATED_AT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new User(id, username, "Ada", UserDivision.CANDIDATE, -1, 0, 0, null, CREATED_AT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new User(id, username, "Ada", UserDivision.CANDIDATE, 0, -1, 0, null, CREATED_AT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new User(id, username, "Ada", UserDivision.CANDIDATE, 0, 0, -1, null, CREATED_AT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void parsesOAuthProviderFromRegistrationId() {
        assertThat(OAuthProvider.fromRegistrationId("google")).isEqualTo(OAuthProvider.GOOGLE);
        assertThat(OAuthProvider.fromRegistrationId("GitHub")).isEqualTo(OAuthProvider.GITHUB);
        assertThatThrownBy(() -> OAuthProvider.fromRegistrationId("twitter"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
