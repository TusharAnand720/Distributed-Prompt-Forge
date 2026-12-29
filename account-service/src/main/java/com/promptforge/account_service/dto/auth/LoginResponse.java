package com.promptforge.account_service.dto.auth;

public record LoginResponse(
        String token,
        UserProfileResponse userProfileResponseDTO) {

}

