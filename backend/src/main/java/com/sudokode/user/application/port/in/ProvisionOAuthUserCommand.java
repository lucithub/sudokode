package com.sudokode.user.application.port.in;

import com.sudokode.user.domain.OAuthProvider;
import java.util.Objects;

public record ProvisionOAuthUserCommand(
        OAuthProvider provider, String providerUserId, String preferredUsername, String displayName) {

    public ProvisionOAuthUserCommand {
        Objects.requireNonNull(provider, "provider must not be null");
        if (providerUserId == null || providerUserId.isBlank()) {
            throw new IllegalArgumentException("providerUserId must not be blank");
        }
        providerUserId = providerUserId.trim();
    }
}
