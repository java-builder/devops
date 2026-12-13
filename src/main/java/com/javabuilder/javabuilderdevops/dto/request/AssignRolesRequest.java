package com.javabuilder.javabuilderdevops.dto.request;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record AssignRolesRequest(
        @NotEmpty(message = "Role names must not be empty")
        List<String> roleNames
) {
}
