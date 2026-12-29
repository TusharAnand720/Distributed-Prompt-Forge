package com.promptforge.account_service.service;

public interface RefreshTokenService {

    Long validateAndRotate(String rawToken);

    void revokeAll(Long userId);

    void revokeOne(String rawToken);

    String issue(Long userId);
}
