package com.promptforge.account_service.controller;

import com.promptforge.account_service.mapper.UserMapper;
import com.promptforge.account_service.repository.UserRepository;
import com.promptforge.common_lib.dto.UserDto;
import com.promptforge.common_lib.error.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1")
@RequiredArgsConstructor
public class InternalAccountController {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @GetMapping("/user/{id}")
    public UserDto getUserByUserId(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(userMapper::toUserDto)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

    }

    @GetMapping("/user/email/{email}")
    public UserDto getUserByEmail(@PathVariable String email) {
        return userRepository.findByUsernameIgnoreCase(email)
                .map(userMapper::toUserDto)
                .orElseThrow(() -> new ResourceNotFoundException("User", email));
    }
}
