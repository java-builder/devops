package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.dto.request.AssignRolesRequest;
import com.javabuilder.javabuilderdevops.dto.request.CreateUserRequest;
import com.javabuilder.javabuilderdevops.dto.response.CreateUserResponse;
import com.javabuilder.javabuilderdevops.dto.response.PageResponse;
import com.javabuilder.javabuilderdevops.dto.response.UserDetailsResponse;

public interface UserService {

    CreateUserResponse createUser(CreateUserRequest request);

    PageResponse<UserDetailsResponse> getAllUsers(int page, int size);

    UserDetailsResponse assignRoles(String userId, AssignRolesRequest request);

    void deleteUser(String id);

    UserDetailsResponse myInfo(String userId);
}
