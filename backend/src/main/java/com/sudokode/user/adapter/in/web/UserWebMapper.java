package com.sudokode.user.adapter.in.web;

import com.sudokode.user.application.port.in.RefreshOutcome;
import com.sudokode.user.domain.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface UserWebMapper {

    @Mapping(target = "username", expression = "java(user.username().value())")
    AuthUserResponse toAuthUserResponse(User user);

    @Mapping(target = "expiresIn", source = "accessTokenExpiresInSeconds")
    RefreshResponse toRefreshResponse(RefreshOutcome.Rotated rotated);
}
