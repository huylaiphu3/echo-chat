package dev.authservice.service.serviceImpl;

import dev.authservice.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtServiceImpl implements JwtService {
    private final SecretKey signingKey;
    private final long accessTokenExpirationTime;

    public JwtServiceImpl(
            @Value("${security.jwt.secret}") String secret,
            @Value("${security.jwt.access-token-expiration-ms:900000}") long accessTokenExpirationTime
    ) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpirationTime = accessTokenExpirationTime;
    }

    @Override
    public String generateToken(UUID userId,String username) {
        Date now = new Date();
        Date expiredAt = new Date(now.getTime() + accessTokenExpirationTime);

        return Jwts.builder().subject(username)
                .claim("userId", userId.toString())
                .issuedAt(now)
                .signWith(signingKey)
                .expiration(expiredAt)
                .compact();
    }

    @Override
    public String getUsernameFromToken(String token) {
        return extractAllClaims(token).getSubject();
    }

    @Override
    public UUID getUserIdFromToken(String token) {
        String userId = extractAllClaims(token).get("userId", String.class);
        return UUID.fromString(userId);
    }

    @Override
    public long getAccessTokenExpiresInSeconds() {
        return accessTokenExpirationTime / 1000;
    }

    @Override
    public boolean validateToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
