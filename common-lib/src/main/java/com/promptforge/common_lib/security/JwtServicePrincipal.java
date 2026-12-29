package com.promptforge.common_lib.security;

public record JwtServicePrincipal(String serviceName, Long actingUserId) {
}
