package com.javabuilder.javabuilderdevops.dto.request;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record AssignPermissionRequest(
        @NotEmpty(message = "Permission codes must not be empty")
        List<String> permissionCodes
) {
}
