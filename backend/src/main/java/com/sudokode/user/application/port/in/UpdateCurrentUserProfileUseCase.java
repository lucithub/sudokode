package com.sudokode.user.application.port.in;

import com.sudokode.user.domain.User;

public interface UpdateCurrentUserProfileUseCase {

    User execute(UpdateCurrentUserProfileCommand command);
}
