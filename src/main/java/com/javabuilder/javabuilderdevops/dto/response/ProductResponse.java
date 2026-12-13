package com.javabuilder.javabuilderdevops.dto.response;

import com.javabuilder.javabuilderdevops.common.ProductStatus;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductResponse {
    private String id;
    private String sku;
    private String name;
    private String description;
    private String thumbnail;
    private BigDecimal price;
    private Integer stockQuantity;
    private ProductStatus status;
    private String categoryId;
    private String categoryName;
}
