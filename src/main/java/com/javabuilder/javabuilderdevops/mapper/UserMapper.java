package com.javabuilder.javabuilderdevops.mapper;

import com.javabuilder.javabuilderdevops.common.UserStatus;
import com.javabuilder.javabuilderdevops.dto.request.CreateUserRequest;
import com.javabuilder.javabuilderdevops.dto.response.CreateUserResponse;
import com.javabuilder.javabuilderdevops.dto.response.UserDetailsResponse;
import com.javabuilder.javabuilderdevops.entity.Role;
import com.javabuilder.javabuilderdevops.entity.User;
import com.javabuilder.javabuilderdevops.entity.UserHasRole;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserMapper {

    public User toUser(CreateUserRequest request) {
        return User.builder()
                .email(request.email())
                .displayName(request.displayName())
                .status(UserStatus.ACTIVE)
                .build();
    }

    public CreateUserResponse toCreateUserResponse(User user) {
        return CreateUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .build();
    }

    public UserDetailsResponse toUserDetailsResponse(User user) {
        List<String> roles = user.getUserHasRoles() == null
                ? List.of()
                : user.getUserHasRoles().stream()
                .map(UserHasRole::getRole)
                .map(Role::getName)
                .toList();

        return UserDetailsResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .status(user.getStatus())
                .roles(roles)
                .build();
    }

    public List<UserDetailsResponse> toUserDetailsResponseList(List<User> users) {
        return users.stream()
                .map(this::toUserDetailsResponse)
                .toList();
    }
}
