package dev.authservice.service;

import dev.authservice.dto.AuthTokenResponse;
import dev.authservice.entity.User;

public interface RefreshTokenService {
    AuthTokenResponse issueTokenPair(User user);
    AuthTokenResponse refresh(String refreshToken);
    void revoke(String refreshToken);
    void revokeAllByUserId(User user);
    void cleanupExpiredTokens();
}
