package com.javabuilder.javabuilderdevops.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateProductRequest(
        @NotBlank(message = "Product SKU must not be blank")
        String sku,

        @NotBlank(message = "Product name must not be blank")
        String name,

        String description,

        String thumbnail,

        @NotNull(message = "Price must not be null")
        @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
        BigDecimal price,

        @NotNull(message = "Stock quantity must not be null")
        @Min(value = 0, message = "Stock quantity must be at least 0")
        Integer stockQuantity,

        String categoryId
) {
}
