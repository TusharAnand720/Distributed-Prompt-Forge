package com.promptforge.common_lib.security;

import com.promptforge.common_lib.dto.UserDto;
import com.promptforge.common_lib.error.TokenHashingException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

@Component
public class AuthUtil {

    @Value("${jwt.secret-key}")
    private String jwtSecretKey;

    @Value("${jwt.access-token-expiration-ms}")
    private Long accessTokenExpirationInMs;

    @Value("${jwt.inter-service-access-token-expiration-ms}")
    private Long interServiceAccessTokenExpirationInMs;

    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(jwtSecretKey.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(UserDto user) {

        Map<String, Object> claims = Map.of(
                "userId", user.id().toString(),
                "username", user.userName(),
                "name", user.name(),
                "type", "USER"
        );

        return Jwts.builder()
                .subject(user.userName())
                .claims(claims)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + accessTokenExpirationInMs))
                .signWith(getSecretKey())
                .compact();
    }

    public String generateServiceToken(String serviceName, Long actingUserId) {
        var builder = Jwts.builder()
                .subject(serviceName)
                .claim("type", "SERVICE")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + interServiceAccessTokenExpirationInMs));
        if (actingUserId != null) {
            builder.claim("actingUserId", actingUserId);
        }
        return builder.signWith(getSecretKey())
                .compact();
    }

    public String generateRefreshToken() {
        byte[] randomBytes = new byte[64];
        new SecureRandom().nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    public JwtUserPrincipal validateAccessToken(String token) {
        Claims claims = getClaims(token);
        Long userId = Long.parseLong(claims.get("userId", String.class));
        String username = claims.get("username", String.class);
        String name = claims.get("name", String.class);

        return new JwtUserPrincipal(userId, name, username, null);
    }

    public JwtServicePrincipal validateServiceToken(String token) {
        Claims claims = getClaims(token);
        if (!"SERVICE".equals(claims.get("type", String.class))) {
            throw new AuthenticationCredentialsNotFoundException("Invalid token, Not a Service token");
        }
        Long actingUserId = claims.get("actingUserId", Long.class);
        return new JwtServicePrincipal(claims.getSubject(), actingUserId);
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSecretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new TokenHashingException("Cannot find algo for hashing");
        }
    }

    public Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (principal instanceof JwtUserPrincipal user) {
            return user.userId();
        }
        if (principal instanceof JwtServicePrincipal serviceUser && serviceUser.actingUserId() != null) {
            return serviceUser.actingUserId();
        }
        throw new AuthenticationCredentialsNotFoundException("No Jwt found");
    }
}
