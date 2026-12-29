package com.promptforge.workspace_service.mapper;

import com.promptforge.common_lib.dto.UserDto;
import com.promptforge.workspace_service.dto.member.MemberResponse;
import com.promptforge.workspace_service.entity.ProjectMember;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProjectMemberMapper {

    @Mapping(target = "userId", source = "id")
    @Mapping(target = "projectRole", constant = "OWNER")
    MemberResponse toProjectMemberResponseFromUser(UserDto user);

    @Mapping(target = "userId", source = "id.userId")
//    @Mapping(target = "username", source = "user.username")
//    @Mapping(target = "name", source = "user.name")
    MemberResponse toProjectMemberResponseFromMember(ProjectMember projectMember);
}
