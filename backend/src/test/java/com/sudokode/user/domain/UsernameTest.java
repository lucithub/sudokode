package com.sudokode.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UsernameTest {

    @Test
    void acceptsValidLowercaseUsername() {
        Username username = Username.of("ada_lovelace_99");

        assertThat(username.value()).isEqualTo("ada_lovelace_99");
    }

    @Test
    void normalizesUppercaseAndSurroundingWhitespace() {
        Username username = Username.of("  Ada_Lovelace  ");

        assertThat(username.value()).isEqualTo("ada_lovelace");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "ab", "a_very_long_username_12345", "bad-dash", "bad space", "ada@home"})
    void rejectsInvalidFormat(String raw) {
        assertThatThrownBy(() -> Username.of(raw)).isInstanceOf(InvalidUsernameException.class);
    }

    @Test
    void rejectsNullUsername() {
        assertThatThrownBy(() -> Username.of(null)).isInstanceOf(InvalidUsernameException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"admin", "api", "auth", "login", "logout", "me", "settings", "users", "sudokode"})
    void rejectsReservedUsernames(String reserved) {
        assertThatThrownBy(() -> Username.of(reserved)).isInstanceOf(InvalidUsernameException.class);
    }

    @Test
    void fromSeedSanitizesValidProviderName() {
        Username username = Username.fromSeed("Grace Hopper!", () -> "abcd");

        assertThat(username.value()).isEqualTo("grace_hopper");
    }

    @Test
    void fromSeedFallsBackToSolverHexWhenSeedIsReservedOrTooShortOrBlank() {
        assertThat(Username.fromSeed("admin", () -> "1a2b").value()).isEqualTo("solver_1a2b");
        assertThat(Username.fromSeed("ab", () -> "c3d4").value()).isEqualTo("solver_c3d4");
        assertThat(Username.fromSeed("   ", () -> "00ff").value()).isEqualTo("solver_00ff");
        assertThat(Username.fromSeed(null, () -> "9e8f").value()).isEqualTo("solver_9e8f");
    }

    @Test
    void withCollisionSuffixAppendsFourHexAndRespectsMaxLength() {
        Username shortName = Username.of("ada");
        assertThat(shortName.withCollisionSuffix("a1b2").value()).isEqualTo("ada_a1b2");

        Username maxLenName = Username.of("abcdefghijklmnopqrstuvwx");
        Username suffixed = maxLenName.withCollisionSuffix("f00d");
        assertThat(suffixed.value()).isEqualTo("abcdefghijklmnopqrs_f00d");
        assertThat(suffixed.value()).hasSize(24);
    }

    @Test
    void rejectsInvalidFourHexSuffix() {
        Username username = Username.of("ada");

        assertThatThrownBy(() -> username.withCollisionSuffix("xyz1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Username.fallback("123")).isInstanceOf(IllegalArgumentException.class);
    }
}
