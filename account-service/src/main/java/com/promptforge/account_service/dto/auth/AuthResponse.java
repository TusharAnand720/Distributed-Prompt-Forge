package com.promptforge.account_service.dto.auth;

public record AuthResponse(
        String token,
        String refreshToken,
        UserProfileResponse userProfileResponseDTO) {

}
