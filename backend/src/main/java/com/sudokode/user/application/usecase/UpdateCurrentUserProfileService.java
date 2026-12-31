package com.sudokode.user.application.usecase;

import com.sudokode.shared.error.DomainException;
import com.sudokode.shared.error.ErrorCode;
import com.sudokode.user.application.port.in.UpdateCurrentUserProfileCommand;
import com.sudokode.user.application.port.in.UpdateCurrentUserProfileUseCase;
import com.sudokode.user.application.port.out.UserRepositoryPort;
import com.sudokode.user.domain.InvalidUsernameException;
import com.sudokode.user.domain.User;
import com.sudokode.user.domain.Username;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UpdateCurrentUserProfileService implements UpdateCurrentUserProfileUseCase {

    private final UserRepositoryPort userRepository;

    public UpdateCurrentUserProfileService(UserRepositoryPort userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository);
    }

    @Override
    public User execute(UpdateCurrentUserProfileCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        if (command.userId() == null) {
            throw new DomainException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
        if (command.username() == null && command.displayName() == null) {
            throw new DomainException(
                    ErrorCode.VALIDATION_ERROR, "At least one of username or displayName must be provided");
        }

        User existing = userRepository
                .findById(command.userId())
                .orElseThrow(() -> new DomainException(ErrorCode.UNAUTHORIZED, "Authenticated user not found"));

        Username nextUsername = resolveNextUsername(existing, command.username());
        String nextDisplayName = command.displayName() != null ? command.displayName() : existing.displayName();

        User updated;
        try {
            updated = existing.withProfile(nextUsername, nextDisplayName);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(ErrorCode.VALIDATION_ERROR, ex.getMessage());
        }

        if (updated.equals(existing)) {
            return existing;
        }
        return userRepository.save(updated);
    }

    private Username resolveNextUsername(User existing, String requestedUsername) {
        if (requestedUsername == null) {
            return existing.username();
        }
        Username parsed;
        try {
            parsed = Username.of(requestedUsername);
        } catch (InvalidUsernameException ex) {
            throw new DomainException(ErrorCode.VALIDATION_ERROR, ex.getMessage());
        }
        if (parsed.value().equals(existing.username().value())) {
            return existing.username();
        }
        userRepository.findByUsernameIgnoreCase(parsed.value()).ifPresent(owner -> {
            if (!owner.id().equals(existing.id())) {
                throw new DomainException(
                        ErrorCode.USERNAME_TAKEN, "Username '" + parsed.value() + "' is already taken");
            }
        });
        return parsed;
    }
}
