package com.sudokode.user.application.port.in;

public interface ProvisionOAuthUserUseCase {

    ProvisionedSession execute(ProvisionOAuthUserCommand command);
}
