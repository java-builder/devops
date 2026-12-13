package com.javabuilder.javabuilderdevops.dto.request;

import com.javabuilder.javabuilderdevops.common.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public record UpdateProductRequest(
        String name,

        String description,

        String thumbnail,

        @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
        BigDecimal price,

        @Min(value = 0, message = "Stock quantity must be at least 0")
        Integer stockQuantity,

        ProductStatus status,

        String categoryId
) {
}
