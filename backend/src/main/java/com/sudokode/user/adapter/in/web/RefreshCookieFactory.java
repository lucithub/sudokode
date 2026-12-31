package com.sudokode.user.adapter.in.web;

import com.sudokode.shared.config.SecurityProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class RefreshCookieFactory {

    private final SecurityProperties.Cookie cookieProperties;
    private final long refreshTokenTtlSeconds;

    public RefreshCookieFactory(SecurityProperties securityProperties) {
        Objects.requireNonNull(securityProperties, "securityProperties must not be null");
        this.cookieProperties =
                Objects.requireNonNull(securityProperties.cookie(), "cookie properties must not be null");
        this.refreshTokenTtlSeconds = securityProperties.jwt().refreshTokenTtlSeconds();
        if (refreshTokenTtlSeconds <= 0) {
            throw new IllegalArgumentException("refreshTokenTtlSeconds must be > 0");
        }
    }

    public ResponseCookie createRefreshCookie(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("rawToken must not be blank");
        }
        return baseCookie(rawToken)
                .maxAge(Duration.ofSeconds(refreshTokenTtlSeconds))
                .build();
    }

    public ResponseCookie createClearCookie() {
        return baseCookie("").maxAge(Duration.ZERO).build();
    }

    public Optional<String> extractRefreshToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        String cookieName = cookieProperties.name();
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName())) {
                String value = cookie.getValue();
                return value != null && !value.isBlank() ? Optional.of(value) : Optional.empty();
            }
        }
        return Optional.empty();
    }

    private ResponseCookie.ResponseCookieBuilder baseCookie(String value) {
        return ResponseCookie.from(cookieProperties.name(), value)
                .httpOnly(true)
                .secure(cookieProperties.secure())
                .sameSite(cookieProperties.sameSite())
                .path(cookieProperties.path());
    }
}
