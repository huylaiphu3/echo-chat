package dev.authservice.service;

import java.util.UUID;

public interface JwtService {
    String generateToken(UUID userId ,String username);
    boolean validateToken(String token);
    String getUsernameFromToken(String token);
    UUID getUserIdFromToken(String token);
    long getAccessTokenExpiresInSeconds();
}
