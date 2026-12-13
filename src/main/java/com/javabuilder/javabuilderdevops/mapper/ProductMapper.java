package com.javabuilder.javabuilderdevops.mapper;

import com.javabuilder.javabuilderdevops.common.ProductStatus;
import com.javabuilder.javabuilderdevops.dto.request.CreateProductRequest;
import com.javabuilder.javabuilderdevops.dto.response.ProductResponse;
import com.javabuilder.javabuilderdevops.entity.Product;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class ProductMapper {

    public Product toProduct(CreateProductRequest request) {
        ProductStatus status = request.stockQuantity() > 0
                ? ProductStatus.ACTIVE
                : ProductStatus.OUT_OF_STOCK;

        return Product.builder()
                .sku(request.sku())
                .name(request.name())
                .description(request.description())
                .thumbnail(request.thumbnail())
                .price(request.price())
                .stockQuantity(request.stockQuantity())
                .status(status)
                .build();
    }

    public ProductResponse toProductResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .description(product.getDescription())
                .thumbnail(product.getThumbnail())
                .price(product.getPrice())
                .stockQuantity(product.getStockQuantity())
                .status(product.getStatus())
                .categoryId(product.getCategory() != null ? product.getCategory().getId() : null)
                .categoryName(product.getCategory() != null ? product.getCategory().getName() : null)
                .build();
    }

    public List<ProductResponse> toProductResponseList(List<Product> products) {
        return products.stream()
                .map(this::toProductResponse)
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
