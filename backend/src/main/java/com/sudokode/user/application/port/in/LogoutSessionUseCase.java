package com.sudokode.user.application.port.in;

public interface LogoutSessionUseCase {

    void execute(String rawRefreshToken);
}
