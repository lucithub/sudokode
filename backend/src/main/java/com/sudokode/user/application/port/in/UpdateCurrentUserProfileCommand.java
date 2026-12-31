package com.sudokode.user.application.port.in;

import java.util.UUID;

public record UpdateCurrentUserProfileCommand(UUID userId, String username, String displayName) {}
