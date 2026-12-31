package com.sudokode.user.adapter.in.web;

import com.sudokode.user.application.port.in.UpdateCurrentUserProfileCommand;
import com.sudokode.user.application.port.in.UpdateCurrentUserProfileUseCase;
import com.sudokode.user.domain.User;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserProfileController {

    private final UpdateCurrentUserProfileUseCase updateCurrentUserProfileUseCase;
    private final UserWebMapper userWebMapper;

    public UserProfileController(
            UpdateCurrentUserProfileUseCase updateCurrentUserProfileUseCase, UserWebMapper userWebMapper) {
        this.updateCurrentUserProfileUseCase = Objects.requireNonNull(updateCurrentUserProfileUseCase);
        this.userWebMapper = Objects.requireNonNull(userWebMapper);
    }

    @PatchMapping("/me")
    public ResponseEntity<AuthUserResponse> updateMe(
            @AuthenticationPrincipal Jwt jwt, @RequestBody UpdateProfileRequest request) {
        UUID userId = AuthenticatedUserId.fromJwt(jwt);
        User updated = updateCurrentUserProfileUseCase.execute(
                new UpdateCurrentUserProfileCommand(userId, request.username(), request.displayName()));
        return ResponseEntity.ok(userWebMapper.toAuthUserResponse(updated));
    }
}
