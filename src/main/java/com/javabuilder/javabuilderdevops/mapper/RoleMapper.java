package com.javabuilder.javabuilderdevops.mapper;

import com.javabuilder.javabuilderdevops.dto.request.CreateRoleRequest;
import com.javabuilder.javabuilderdevops.dto.response.AssignPermissionResponse;
import com.javabuilder.javabuilderdevops.dto.response.CreateRoleResponse;
import com.javabuilder.javabuilderdevops.dto.response.RoleDetailResponse;
import com.javabuilder.javabuilderdevops.entity.Permission;
import com.javabuilder.javabuilderdevops.entity.Role;
import com.javabuilder.javabuilderdevops.entity.RoleHasPermission;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class RoleMapper {

    public Role toRole(CreateRoleRequest request) {
        return Role.builder()
                .name(request.name())
                .description(request.description())
                .build();
    }

    public CreateRoleResponse toCreateRoleResponse(Role role, List<Permission> permissions) {
        return CreateRoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .permissions(permissions.stream().map(Permission::getCode).toList())
                .build();
    }

    public RoleDetailResponse toRoleDetailResponse(Role role) {
        List<String> permissionNames = role.getRoleHasPermissions() == null ? new ArrayList<>()
                : role.getRoleHasPermissions().stream()
                .map(RoleHasPermission::getPermission)
                .map(Permission::getCode)
                .collect(Collectors.toCollection(ArrayList::new));

        return RoleDetailResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .permissions(permissionNames)
                .build();
    }

    public List<RoleDetailResponse> toRoleDetailResponseList(List<Role> roles) {
        return roles.stream()
                .map(this::toRoleDetailResponse)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public AssignPermissionResponse toAssignPermissionResponse(Role role, List<Permission> permissions) {
        return AssignPermissionResponse.builder()
                .roleId(role.getId())
                .roleName(role.getName())
                .permissions(permissions.stream().map(Permission::getCode).toList())
                .build();
    }
}
