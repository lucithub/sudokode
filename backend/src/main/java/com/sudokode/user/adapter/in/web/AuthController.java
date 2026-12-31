package com.sudokode.user.adapter.in.web;

import com.sudokode.shared.error.DomainException;
import com.sudokode.shared.error.ErrorCode;
import com.sudokode.user.application.port.in.GetCurrentUserUseCase;
import com.sudokode.user.application.port.in.LogoutSessionUseCase;
import com.sudokode.user.application.port.in.RefreshOutcome;
import com.sudokode.user.application.port.in.RefreshSessionUseCase;
import com.sudokode.user.domain.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RefreshSessionUseCase refreshSessionUseCase;
    private final LogoutSessionUseCase logoutSessionUseCase;
    private final GetCurrentUserUseCase getCurrentUserUseCase;
    private final RefreshCookieFactory refreshCookieFactory;
    private final UserWebMapper userWebMapper;

    public AuthController(
            RefreshSessionUseCase refreshSessionUseCase,
            LogoutSessionUseCase logoutSessionUseCase,
            GetCurrentUserUseCase getCurrentUserUseCase,
            RefreshCookieFactory refreshCookieFactory,
            UserWebMapper userWebMapper) {
        this.refreshSessionUseCase = Objects.requireNonNull(refreshSessionUseCase);
        this.logoutSessionUseCase = Objects.requireNonNull(logoutSessionUseCase);
        this.getCurrentUserUseCase = Objects.requireNonNull(getCurrentUserUseCase);
        this.refreshCookieFactory = Objects.requireNonNull(refreshCookieFactory);
        this.userWebMapper = Objects.requireNonNull(userWebMapper);
    }

    @PostMapping("/refresh")
    public ResponseEntity<RefreshResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        String rawRefreshToken =
                refreshCookieFactory.extractRefreshToken(request).orElse(null);
        RefreshOutcome outcome = refreshSessionUseCase.execute(rawRefreshToken);

        return switch (outcome) {
            case RefreshOutcome.Rotated rotated -> {
                response.addHeader(
                        HttpHeaders.SET_COOKIE,
                        refreshCookieFactory
                                .createRefreshCookie(rotated.refreshToken())
                                .toString());
                yield ResponseEntity.ok(userWebMapper.toRefreshResponse(rotated));
            }
            case RefreshOutcome.Invalid ignored -> {
                response.addHeader(
                        HttpHeaders.SET_COOKIE,
                        refreshCookieFactory.createClearCookie().toString());
                throw new DomainException(ErrorCode.INVALID_REFRESH_TOKEN, "Invalid or expired refresh token");
            }
        };
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        refreshCookieFactory.extractRefreshToken(request).ifPresent(logoutSessionUseCase::execute);
        response.addHeader(
                HttpHeaders.SET_COOKIE, refreshCookieFactory.createClearCookie().toString());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<AuthUserResponse> me(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = AuthenticatedUserId.fromJwt(jwt);
        User user = getCurrentUserUseCase.execute(userId);
        return ResponseEntity.ok(userWebMapper.toAuthUserResponse(user));
    }
}
