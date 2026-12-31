package com.sudokode.user.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class Sha256RefreshTokenCryptoAdapterTest {

    private final Sha256RefreshTokenCryptoAdapter adapter = new Sha256RefreshTokenCryptoAdapter();

    @Test
    void generatesUrlSafeDistinctOpaqueTokensWith256BitsOfEntropy() {
        String first = adapter.generateOpaqueToken();
        String second = adapter.generateOpaqueToken();

        assertThat(first).matches("^[A-Za-z0-9_-]{43}$");
        assertThat(second).matches("^[A-Za-z0-9_-]{43}$");
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void computesDeterministicSha256HexDigest() {
        String first = adapter.sha256Hex("abc");
        String second = adapter.sha256Hex("abc");
        String other = adapter.sha256Hex("abd");

        assertThat(first).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(second).isEqualTo(first);
        assertThat(other).isNotEqualTo(first);
    }

    @Test
    void rejectsNullOrBlankTokenForHashing() {
        assertThatThrownBy(() -> adapter.sha256Hex(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> adapter.sha256Hex("   ")).isInstanceOf(IllegalArgumentException.class);
    }
}
