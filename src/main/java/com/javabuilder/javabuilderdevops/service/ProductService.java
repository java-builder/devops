package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.common.ProductStatus;
import com.javabuilder.javabuilderdevops.dto.request.CreateProductRequest;
import com.javabuilder.javabuilderdevops.dto.request.UpdateProductRequest;
import com.javabuilder.javabuilderdevops.dto.response.PageResponse;
import com.javabuilder.javabuilderdevops.dto.response.ProductResponse;

import java.math.BigDecimal;

public interface ProductService {

    PageResponse<ProductResponse> getAllProducts(
            int page,
            int size,
            String keyword,
            String categoryId,
            ProductStatus status,
            BigDecimal minPrice,
            BigDecimal maxPrice
    );

    ProductResponse getProductById(String id);

    ProductResponse createProduct(CreateProductRequest request);

    ProductResponse updateProduct(String id, UpdateProductRequest request);

    void deleteProduct(String id);
}
