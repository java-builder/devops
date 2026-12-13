package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.common.RoleName;
import com.javabuilder.javabuilderdevops.dto.request.AssignPermissionRequest;
import com.javabuilder.javabuilderdevops.dto.request.CreateRoleRequest;
import com.javabuilder.javabuilderdevops.dto.response.AssignPermissionResponse;
import com.javabuilder.javabuilderdevops.dto.response.CreateRoleResponse;
import com.javabuilder.javabuilderdevops.dto.response.RoleDetailResponse;
import com.javabuilder.javabuilderdevops.entity.Role;

import java.util.List;

public interface RoleService {

    Role getRoleByName(RoleName roleName);

    CreateRoleResponse createRole(CreateRoleRequest request);

    List<RoleDetailResponse> getAllRoles();

    AssignPermissionResponse assignPermission(String roleId, AssignPermissionRequest request);

    List<RoleDetailResponse> getPermissionByRoleNames(List<String> roleNames);
}
