package com.sudokode.user.application.usecase;

import com.sudokode.shared.error.DomainException;
import com.sudokode.shared.error.ErrorCode;
import com.sudokode.user.application.port.in.GetCurrentUserUseCase;
import com.sudokode.user.application.port.out.UserRepositoryPort;
import com.sudokode.user.domain.User;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GetCurrentUserService implements GetCurrentUserUseCase {

    private final UserRepositoryPort userRepository;

    public GetCurrentUserService(UserRepositoryPort userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository);
    }

    @Override
    public User execute(UUID userId) {
        if (userId == null) {
            throw new DomainException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
        return userRepository
                .findById(userId)
                .orElseThrow(() -> new DomainException(ErrorCode.UNAUTHORIZED, "Authenticated user not found"));
    }
}
