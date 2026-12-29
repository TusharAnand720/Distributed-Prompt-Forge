package com.promptforge.account_service.mapper;

import com.promptforge.account_service.dto.auth.SignUpRequest;
import com.promptforge.account_service.dto.auth.UserProfileResponse;
import com.promptforge.account_service.entity.User;
import com.promptforge.common_lib.dto.UserDto;
import com.promptforge.common_lib.security.JwtUserPrincipal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    User toEntityFromSignUpRequest(SignUpRequest signUpRequest);

    UserProfileResponse toUserProfileResponse(User user);

    @Mapping(source = "userId", target = "id")
    UserProfileResponse toUserProfileResponse(JwtUserPrincipal jwtUserPrincipal);

    @Mapping(source = "username", target = "userName")
    UserDto toUserDto(User user);
}
