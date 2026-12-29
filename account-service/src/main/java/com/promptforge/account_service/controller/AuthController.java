package com.promptforge.account_service.controller;

import com.promptforge.account_service.dto.auth.AuthResponse;
import com.promptforge.account_service.dto.auth.LoginRequest;
import com.promptforge.account_service.dto.auth.LoginResponse;
import com.promptforge.account_service.dto.auth.SignUpRequest;
import com.promptforge.account_service.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    @Value("${jwt.refresh-token-expiration-ms}")
    private long refreshTtlMs;

    @PostMapping("/signup")
    public ResponseEntity<LoginResponse> signUp(@RequestBody @Valid SignUpRequest signUpRequest) {
        AuthResponse authResponse = authService.signup(signUpRequest);
        ResponseCookie cookie = buildCookie(authResponse.refreshToken());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new LoginResponse(authResponse.token(), authResponse.userProfileResponseDTO()));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody @Valid LoginRequest loginRequest) {
        AuthResponse authResponse = authService.login(loginRequest);
        ResponseCookie cookie = buildCookie(authResponse.refreshToken());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new LoginResponse(authResponse.token(), authResponse.userProfileResponseDTO()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@CookieValue(name = "refreshToken", required = false) String rawRefreshToken) {
        AuthResponse authResponse = authService.refresh(rawRefreshToken);
        ResponseCookie cookie = buildCookie(authResponse.refreshToken());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new LoginResponse(authResponse.token(), authResponse.userProfileResponseDTO()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = "refreshToken", required = false) String rawRefreshToken) {
        authService.logout(rawRefreshToken);
        ResponseCookie expired = ResponseCookie.from("refreshToken", "")
                .httpOnly(true).secure(true).sameSite("Strict").path("/account/auth").maxAge(0).build();

        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, expired.toString()).build();
    }

    private ResponseCookie buildCookie(String refreshToken) {
        return ResponseCookie.from("refreshToken", refreshToken)
                .httpOnly(true)
                .secure(true)          // false only for local http dev if needed
                .sameSite("Strict")
                .path("/account/auth")  // scoped narrowly, matches your context-path + auth routes
                .maxAge(Duration.ofMillis(refreshTtlMs))
                .build();
    }
}
