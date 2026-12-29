package com.sudokode.user.application.port.in;

import com.sudokode.user.domain.User;
import java.util.UUID;

public interface GetCurrentUserUseCase {

    User execute(UUID userId);
}
