package com.sudokode.shared.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

public class CookieOAuth2AuthorizationRequestRepository
        implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    public static final String COOKIE_NAME = "sk_oauth2_auth_req";
    public static final int MAX_AGE_SECONDS = 180;

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final byte[] KEY_DERIVATION_CONTEXT = "sudokode-oauth2-auth-req-v1".getBytes(StandardCharsets.UTF_8);
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final SecretKeySpec signingKey;
    private final boolean cookieSecure;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public CookieOAuth2AuthorizationRequestRepository(
            byte[] masterKeyBytes, boolean cookieSecure, ObjectMapper objectMapper, Clock clock) {
        if (masterKeyBytes == null || masterKeyBytes.length < JwtSecretResolver.MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("masterKeyBytes must be at least 32 bytes");
        }
        this.signingKey = new SecretKeySpec(deriveSigningKey(masterKeyBytes), HMAC_ALGORITHM);
        this.cookieSecure = cookieSecure;
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        String cookieValue = extractCookie(request);
        if (cookieValue == null || cookieValue.isBlank()) {
            return null;
        }
        return verifyAndDeserialize(cookieValue);
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest authorizationRequest, HttpServletRequest request, HttpServletResponse response) {
        if (authorizationRequest == null) {
            clearCookie(response);
            return;
        }
        String signedValue = serializeAndSign(authorizationRequest);
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, signedValue)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofSeconds(MAX_AGE_SECONDS))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request, HttpServletResponse response) {
        OAuth2AuthorizationRequest authorizationRequest = loadAuthorizationRequest(request);
        if (extractCookie(request) != null) {
            clearCookie(response);
        }
        return authorizationRequest;
    }

    public void clearCookie(HttpServletResponse response) {
        ResponseCookie cleared = ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cleared.toString());
    }

    private String serializeAndSign(OAuth2AuthorizationRequest authorizationRequest) {
        SerializedAuthRequest payload = new SerializedAuthRequest(
                authorizationRequest.getAuthorizationUri(),
                authorizationRequest.getClientId(),
                authorizationRequest.getRedirectUri(),
                authorizationRequest.getScopes(),
                authorizationRequest.getState(),
                authorizationRequest.getAdditionalParameters(),
                authorizationRequest.getAuthorizationRequestUri(),
                authorizationRequest.getAttributes(),
                clock.instant().getEpochSecond());
        try {
            byte[] payloadBytes = objectMapper.writeValueAsBytes(payload);
            byte[] signature = computeHmac(signingKey, payloadBytes);
            return URL_ENCODER.encodeToString(payloadBytes) + "." + URL_ENCODER.encodeToString(signature);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to serialize OAuth2 authorization request", ex);
        }
    }

    private OAuth2AuthorizationRequest verifyAndDeserialize(String cookieValue) {
        int separator = cookieValue.indexOf('.');
        if (separator <= 0 || separator != cookieValue.lastIndexOf('.') || separator == cookieValue.length() - 1) {
            return null;
        }
        try {
            byte[] payloadBytes = URL_DECODER.decode(cookieValue.substring(0, separator));
            byte[] providedSignature = URL_DECODER.decode(cookieValue.substring(separator + 1));
            byte[] expectedSignature = computeHmac(signingKey, payloadBytes);
            if (!MessageDigest.isEqual(expectedSignature, providedSignature)) {
                return null;
            }
            SerializedAuthRequest payload = objectMapper.readValue(payloadBytes, SerializedAuthRequest.class);
            long ageSeconds = clock.instant().getEpochSecond() - payload.issuedAtEpochSeconds();
            if (ageSeconds < 0 || ageSeconds > MAX_AGE_SECONDS) {
                return null;
            }
            return OAuth2AuthorizationRequest.authorizationCode()
                    .authorizationUri(payload.authorizationUri())
                    .clientId(payload.clientId())
                    .redirectUri(payload.redirectUri())
                    .scopes(payload.scopes() != null ? payload.scopes() : Set.of())
                    .state(payload.state())
                    .additionalParameters(
                            payload.additionalParameters() != null ? payload.additionalParameters() : Map.of())
                    .authorizationRequestUri(payload.authorizationRequestUri())
                    .attributes(payload.attributes() != null ? payload.attributes() : Map.of())
                    .build();
        } catch (IllegalArgumentException | IOException ex) {
            return null;
        }
    }

    private String extractCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private static byte[] deriveSigningKey(byte[] masterKeyBytes) {
        return computeHmac(new SecretKeySpec(masterKeyBytes, HMAC_ALGORITHM), KEY_DERIVATION_CONTEXT);
    }

    private static byte[] computeHmac(SecretKeySpec key, byte[] data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(key);
            return mac.doFinal(data);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC-SHA256 computation failed", ex);
        }
    }

    private record SerializedAuthRequest(
            String authorizationUri,
            String clientId,
            String redirectUri,
            Set<String> scopes,
            String state,
            Map<String, Object> additionalParameters,
            String authorizationRequestUri,
            Map<String, Object> attributes,
            long issuedAtEpochSeconds) {}
}
