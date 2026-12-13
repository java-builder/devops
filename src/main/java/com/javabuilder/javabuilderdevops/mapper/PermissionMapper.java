package com.javabuilder.javabuilderdevops.mapper;

import com.javabuilder.javabuilderdevops.dto.request.CreatePermissionRequest;
import com.javabuilder.javabuilderdevops.dto.response.CreatePermissionResponse;
import com.javabuilder.javabuilderdevops.dto.response.PermissionResponse;
import com.javabuilder.javabuilderdevops.entity.Permission;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PermissionMapper {

    public Permission toPermission(CreatePermissionRequest request) {
        return Permission.builder()
                .code(request.code())
                .description(request.description())
                .build();
    }

    public CreatePermissionResponse toCreatePermissionResponse(Permission permission, List<String> assignedRoles) {
        return CreatePermissionResponse.builder()
                .id(permission.getId())
                .code(permission.getCode())
                .description(permission.getDescription())
                .assignedRoles(assignedRoles)
                .build();
    }

    public PermissionResponse toPermissionResponse(Permission permission) {
        return PermissionResponse.builder()
                .id(permission.getId())
                .code(permission.getCode())
                .description(permission.getDescription())
                .build();
    }

    public List<PermissionResponse> toPermissionResponseList(List<Permission> permissions) {
        return permissions.stream()
                .map(this::toPermissionResponse)
                .toList();
    }
}
