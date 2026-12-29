package com.promptforge.account_service.service.impl;

import com.promptforge.account_service.service.RefreshTokenService;
import com.promptforge.common_lib.error.InvalidRefreshTokenException;
import com.promptforge.common_lib.security.AuthUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final AuthUtil authUtil;

    private final StringRedisTemplate redisTemplate;

    @Value("${jwt.refresh-token-expiration-ms}")
    private Long refreshTokenExpirationInMs;

    @Override
    public Long validateAndRotate(String rawToken) {
        String hashedToken = authUtil.hashToken(rawToken);
        String userIdInStr = redisTemplate.opsForValue().getAndDelete("refresh:" + hashedToken);
        if (userIdInStr == null) {
            throw new InvalidRefreshTokenException();
        }
        redisTemplate.opsForSet().remove("user:" + userIdInStr + ":refreshTokens", hashedToken);
        return Long.valueOf(userIdInStr);
    }

    @Override
    public void revokeAll(Long userId) {
        String setKey = "user:" + userId + ":refreshTokens";
        Set<String> hashes = redisTemplate.opsForSet().members(setKey);
        if (hashes != null) {
            hashes.forEach(h -> redisTemplate.delete("refresh:" + h));
        }
        redisTemplate.delete(setKey);
    }

    @Override
    public void revokeOne(String rawToken) {

    }

    @Override
    public String issue(Long userId) {
        String rawToken = authUtil.generateRefreshToken();
        String hashedToken = authUtil.hashToken(rawToken);
        redisTemplate.opsForValue().set("refresh:" + hashedToken, userId.toString(), Duration.ofMillis(refreshTokenExpirationInMs));
        redisTemplate.opsForSet().add("user:" + userId + ":refreshTokens", hashedToken);
        return rawToken;
    }
}
