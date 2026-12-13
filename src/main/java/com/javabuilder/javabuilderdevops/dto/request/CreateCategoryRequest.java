package com.javabuilder.javabuilderdevops.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreateCategoryRequest(
        @NotBlank(message = "Category name must not be blank")
        String name,

        String slug,

        String description
) {
}
