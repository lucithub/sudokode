package com.sudokode.user.adapter.in.web;

import java.util.UUID;

public record AuthUserResponse(UUID id, String username, String displayName) {}
