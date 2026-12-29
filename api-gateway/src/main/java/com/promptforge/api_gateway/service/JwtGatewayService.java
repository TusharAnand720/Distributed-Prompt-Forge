package com.promptforge.api_gateway.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Service
public class JwtGatewayService {
    @Value("${jwt.secret-key:}")
    public String jwtSecretKey;

    public void validateToken(String token) {
        getClaims(token);
    }

    public void validateServiceToken(String token) {
        Claims claims = getClaims(token);
        if (!"SERVICE".equals(claims.get("type", String.class))) {
            throw new JwtException("Invalid token, not a service token");
        }
    }

    private Claims getClaims(String token) {
        SecretKey secretKey = Keys.hmacShaKeyFor(jwtSecretKey.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser().verifyWith(secretKey).build().parseSignedClaims(token).getPayload();
    }

}
