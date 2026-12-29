package com.promptforge.account_service.service.impl;

import com.promptforge.account_service.dto.auth.AuthResponse;
import com.promptforge.account_service.dto.auth.LoginRequest;
import com.promptforge.account_service.dto.auth.SignUpRequest;
import com.promptforge.account_service.entity.User;
import com.promptforge.account_service.events.KafkaProducer;
import com.promptforge.account_service.mapper.UserMapper;
import com.promptforge.account_service.repository.UserRepository;
import com.promptforge.account_service.service.AuthService;
import com.promptforge.account_service.service.RefreshTokenService;
import com.promptforge.common_lib.error.BadRequestException;
import com.promptforge.common_lib.error.InvalidRefreshTokenException;
import com.promptforge.common_lib.security.AuthUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor

@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;

    private final UserMapper userMapper;

    private final PasswordEncoder passwordEncoder;
    private final AuthUtil authUtil;

    private final AuthenticationManager authenticationManager;

    private final RefreshTokenService refreshTokenService;

    private final KafkaProducer kafkaProducer;

    @Override
    public AuthResponse signup(SignUpRequest signUpRequest) {
        userRepository.findByUsername(signUpRequest.username()).ifPresent(user -> {
            throw new BadRequestException("User already exits with username: " + signUpRequest.username());
        });

        User user = userMapper.toEntityFromSignUpRequest(signUpRequest);
        user.setPassword(passwordEncoder.encode(signUpRequest.password()));
        user = userRepository.save(user);

        String token = authUtil.generateAccessToken(userMapper.toUserDto(user));
        String refreshToken = refreshTokenService.issue(user.getId());

        kafkaProducer.produceUserSignupEvent(user.getId());
        
        return new AuthResponse(token, refreshToken, userMapper.toUserProfileResponse(user));
    }

    @Override
    public AuthResponse login(LoginRequest loginRequest) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.username(), loginRequest.password())
        );
        User user = userRepository.findByUsername(loginRequest.username())
                .orElseThrow();

        String token = authUtil.generateAccessToken(userMapper.toUserDto(user));
        String refreshToken = refreshTokenService.issue(user.getId());

        return new AuthResponse(token, refreshToken, userMapper.toUserProfileResponse(user));
    }

    @Override
    public AuthResponse refresh(String refreshToken) {
        if (refreshToken == null) throw new InvalidRefreshTokenException();

        Long userId = refreshTokenService.validateAndRotate(refreshToken);
        String newRawRefreshToken = refreshTokenService.issue(userId);

        User user = userRepository.getReferenceById(userId);
        String newAccessToken = authUtil.generateAccessToken(userMapper.toUserDto(user));

        return new AuthResponse(newAccessToken, newRawRefreshToken, userMapper.toUserProfileResponse(user));
    }

    @Override
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null) {
            Long userId = refreshTokenService.validateAndRotate(rawRefreshToken); // or a non-rotating lookup if you don't want to treat logout as a rotation
            refreshTokenService.revokeAll(userId);
        }
    }
}
