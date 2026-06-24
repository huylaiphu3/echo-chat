package dev.apigateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtProvider {
    @Value("${security.jwt.secret}")
    private String secretKey;

    public String getUsernameFromToken(String token){
        return getClaimsFromToken(token).getSubject();
    }
    public Date getIssuedAtDateFromToken(String token){
        return getClaimsFromToken(token).getIssuedAt();
    }
    public UUID getUserIdFromToken(String token){
        return UUID.fromString(getClaimsFromToken(token).get("userId", String.class));
    }
    public boolean isTokenExpired(String token){
        return getClaimsFromToken(token).getExpiration().before(new Date());
    }
    public Claims getClaimsFromToken(String token){
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(token).getPayload();
    }
    public boolean validateToken(String token){
        try{
            getClaimsFromToken(token);
            return true;
        } catch (Exception e){
            return false;
        }
    }



}
