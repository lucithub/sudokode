package com.sudokode.user.adapter.in.web;

import com.sudokode.shared.error.DomainException;
import com.sudokode.shared.error.ErrorCode;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

final class AuthenticatedUserId {

    private AuthenticatedUserId() {}

    static UUID fromJwt(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw new DomainException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException ex) {
            throw new DomainException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
    }
}
