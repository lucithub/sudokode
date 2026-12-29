package com.sudokode.user.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sudokode.shared.error.DomainException;
import com.sudokode.shared.error.ErrorCode;
import com.sudokode.user.application.port.in.UpdateCurrentUserProfileCommand;
import com.sudokode.user.application.usecase.InMemoryAuthFakes.InMemoryUserRepository;
import com.sudokode.user.domain.User;
import com.sudokode.user.domain.Username;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UpdateCurrentUserProfileServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-29T10:00:00Z");

    private InMemoryUserRepository userRepository;
    private UpdateCurrentUserProfileService service;
    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        service = new UpdateCurrentUserProfileService(userRepository);
        alice = userRepository.save(User.createNew(UUID.randomUUID(), Username.of("alice"), "Alice", NOW));
        bob = userRepository.save(User.createNew(UUID.randomUUID(), Username.of("bob_smith"), "Bob", NOW));
    }

    @Test
    void updatesUsernameOnlyDisplayNameOnlyAndBothFields() {
        User afterUsername = service.execute(new UpdateCurrentUserProfileCommand(alice.id(), "alice_99", null));
        assertThat(afterUsername.username().value()).isEqualTo("alice_99");
        assertThat(afterUsername.displayName()).isEqualTo("Alice");

        User afterDisplayName =
                service.execute(new UpdateCurrentUserProfileCommand(alice.id(), null, "  Alice Lovelace  "));
        assertThat(afterDisplayName.username().value()).isEqualTo("alice_99");
        assertThat(afterDisplayName.displayName()).isEqualTo("Alice Lovelace");

        User afterBoth = service.execute(new UpdateCurrentUserProfileCommand(alice.id(), "alice_dev", "Alice D."));
        assertThat(afterBoth.username().value()).isEqualTo("alice_dev");
        assertThat(afterBoth.displayName()).isEqualTo("Alice D.");
    }

    @Test
    void succeedsIdempotentlyWhenUsernameIsUnchangedOrCaseOnlyChange() {
        User unchanged = service.execute(new UpdateCurrentUserProfileCommand(alice.id(), "alice", null));
        assertThat(unchanged).isEqualTo(alice);

        User caseOnly = service.execute(new UpdateCurrentUserProfileCommand(alice.id(), "ALICE", null));
        assertThat(caseOnly.username().value()).isEqualTo("alice");
        assertThat(caseOnly.id()).isEqualTo(alice.id());
    }

    @Test
    void rejectsEmptyPatchAndInvalidOrReservedUsernamesAndBadDisplayNameWithValidationError() {
        assertDomainError(new UpdateCurrentUserProfileCommand(alice.id(), null, null), ErrorCode.VALIDATION_ERROR);
        assertDomainError(new UpdateCurrentUserProfileCommand(alice.id(), "ab", null), ErrorCode.VALIDATION_ERROR);
        assertDomainError(new UpdateCurrentUserProfileCommand(alice.id(), "admin", null), ErrorCode.VALIDATION_ERROR);
        assertDomainError(
                new UpdateCurrentUserProfileCommand(alice.id(), "bad-handle!", null), ErrorCode.VALIDATION_ERROR);
        assertDomainError(new UpdateCurrentUserProfileCommand(alice.id(), null, "   "), ErrorCode.VALIDATION_ERROR);
        assertDomainError(
                new UpdateCurrentUserProfileCommand(alice.id(), null, "X".repeat(51)), ErrorCode.VALIDATION_ERROR);
    }

    @Test
    void rejectsCaseInsensitiveCollisionWithAnotherUserAsUsernameTaken() {
        assertDomainError(new UpdateCurrentUserProfileCommand(alice.id(), "BOB_SMITH", null), ErrorCode.USERNAME_TAKEN);
    }

    @Test
    void rejectsUnknownOrMissingUserWithUnauthorized() {
        assertDomainError(
                new UpdateCurrentUserProfileCommand(UUID.randomUUID(), "new_name", null), ErrorCode.UNAUTHORIZED);
        assertDomainError(new UpdateCurrentUserProfileCommand(null, "new_name", null), ErrorCode.UNAUTHORIZED);
    }

    private void assertDomainError(UpdateCurrentUserProfileCommand command, ErrorCode expected) {
        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(expected);
    }
}
