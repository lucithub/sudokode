package com.sudokode.user.application.port.in;

public interface RefreshSessionUseCase {

    RefreshOutcome execute(String rawRefreshToken);
}
