package com.sudokode.user.adapter.in.web;

public record RefreshResponse(String accessToken, long expiresIn, AuthUserResponse user) {}
