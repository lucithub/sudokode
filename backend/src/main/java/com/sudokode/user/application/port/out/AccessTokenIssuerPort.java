package com.sudokode.user.application.port.out;

import com.sudokode.user.domain.User;

public interface AccessTokenIssuerPort {

    IssuedAccessToken issue(User user);

    record IssuedAccessToken(String token, long expiresInSeconds) {}
}
