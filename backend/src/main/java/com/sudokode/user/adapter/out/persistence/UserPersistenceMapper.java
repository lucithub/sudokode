package com.sudokode.user.adapter.out.persistence;

import com.sudokode.user.domain.RefreshToken;
import com.sudokode.user.domain.User;
import com.sudokode.user.domain.Username;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface UserPersistenceMapper {

    UserJpaEntity toEntity(User user);

    User toDomain(UserJpaEntity entity);

    RefreshTokenJpaEntity toEntity(RefreshToken token);

    @Mapping(target = "markRotated", ignore = true)
    @Mapping(target = "markRevoked", ignore = true)
    RefreshToken toDomain(RefreshTokenJpaEntity entity);

    default String map(Username username) {
        return username == null ? null : username.value();
    }

    default Username map(String value) {
        return value == null ? null : Username.of(value);
    }
}
