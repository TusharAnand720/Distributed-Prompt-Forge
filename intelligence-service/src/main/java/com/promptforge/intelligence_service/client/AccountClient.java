package com.promptforge.intelligence_service.client;

import com.promptforge.common_lib.dto.UserDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Optional;

@FeignClient(name = "account-service", path = "/account", url = "${ACCOUNT_SERVICE_URI:}")
public interface AccountClient {

    @GetMapping("/internal/v1/user/{id}")
    Optional<UserDto> getUserByUserId(@PathVariable Long id);

    @GetMapping("/internal/v1/user/email/{email}")
    Optional<UserDto> getUserByEmail(@PathVariable String email);
}
