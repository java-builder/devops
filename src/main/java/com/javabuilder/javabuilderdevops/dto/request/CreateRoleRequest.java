package com.javabuilder.javabuilderdevops.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record CreateRoleRequest(
        @NotBlank(message = "Role name must not be blank")
        String name,

        String description,

        List<String> permissionIds
) {
}
