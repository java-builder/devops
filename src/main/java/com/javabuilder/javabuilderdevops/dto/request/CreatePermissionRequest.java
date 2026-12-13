package com.javabuilder.javabuilderdevops.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record CreatePermissionRequest(
        @NotBlank(message = "Permission code must not be blank")
        String code,

        String description,

        List<String> roleIds
) {
}
