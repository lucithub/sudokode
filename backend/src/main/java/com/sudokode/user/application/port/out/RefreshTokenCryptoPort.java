package com.sudokode.user.application.port.out;

public interface RefreshTokenCryptoPort {

    String generateOpaqueToken();

    String sha256Hex(String rawToken);
}
