package com.sudokode.shared.config;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

public final class JwtSecretResolver {

    public static final int MIN_SECRET_BYTES = 32;
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private JwtSecretResolver() {}

    public static SecretKey resolveSecretKey(String rawSecret, boolean prod) {
        return new SecretKeySpec(resolveKeyBytes(rawSecret, prod), HMAC_ALGORITHM);
    }

    public static byte[] resolveKeyBytes(String rawSecret, boolean prod) {
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalStateException("JWT secret must not be blank");
        }
        String trimmed = rawSecret.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (prod && (lower.contains("replace_with") || lower.contains("change_me"))) {
            throw new IllegalStateException("JWT secret must not use a placeholder value in production");
        }

        byte[] base64Decoded = tryBase64Decode(trimmed);
        if (base64Decoded != null && base64Decoded.length >= MIN_SECRET_BYTES) {
            return base64Decoded;
        }

        if (prod) {
            throw new IllegalStateException(
                    "JWT secret in production must be valid Base64 decoding to at least 32 bytes");
        }

        byte[] utf8Bytes = trimmed.getBytes(StandardCharsets.UTF_8);
        if (utf8Bytes.length >= MIN_SECRET_BYTES) {
            return utf8Bytes;
        }

        throw new IllegalStateException("JWT secret must decode to at least 32 bytes");
    }

    private static byte[] tryBase64Decode(String value) {
        try {
            return Base64.getDecoder().decode(value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
