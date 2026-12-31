package com.sudokode.user.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.shared.error.DomainException;
import com.sudokode.shared.error.ErrorCode;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.InMemoryUserRepository;
import com.sudokode.user.domain.User;
import com.sudokode.user.domain.Username;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GetCurrentUserServiceTest {

    private InMemoryUserRepository userRepository;
    private GetCurrentUserService service;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        service = new GetCurrentUserService(userRepository);
    }

    @Test
    void returnsExistingUserById() {
        User user = userRepository.save(User.createNew(
                UUID.randomUUID(), Username.of("ada_lovelace"), "Ada", Instant.parse("2026-12-29T10:00:00Z")));

        User result = service.execute(user.id());

        assertThat(result).isEqualTo(user);
    }

    @Test
    void throwsUnauthorizedWhenUserIdIsMissingOrNotFound() {
        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(ErrorCode.UNAUTHORIZED);

        assertThatThrownBy(() -> service.execute(UUID.randomUUID()))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(ErrorCode.UNAUTHORIZED);
    }
}
