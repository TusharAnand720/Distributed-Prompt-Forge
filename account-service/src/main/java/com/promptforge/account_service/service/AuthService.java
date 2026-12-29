package com.promptforge.account_service.service;

import com.promptforge.account_service.dto.auth.AuthResponse;
import com.promptforge.account_service.dto.auth.LoginRequest;
import com.promptforge.account_service.dto.auth.SignUpRequest;

public interface AuthService {

    AuthResponse signup(SignUpRequest signUpRequest);

    AuthResponse login(LoginRequest loginRequest);

    AuthResponse refresh(String refreshToken);

    void logout(String rawRefreshToken);
}
