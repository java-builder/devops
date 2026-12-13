package com.javabuilder.javabuilderdevops.repository.specification;

import com.javabuilder.javabuilderdevops.common.ProductStatus;
import com.javabuilder.javabuilderdevops.entity.Product;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

public final class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<Product> hasKeyword(String keyword) {
        return (root, _, cb) -> {
            if (keyword == null || keyword.isBlank()) {
                return null;
            }
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("sku")), pattern)
            );
        };
    }

    public static Specification<Product> hasCategoryId(String categoryId) {
        return (root, _, cb) -> {
            if (categoryId == null || categoryId.isBlank()) {
                return null;
            }
            return cb.equal(root.get("category").get("id"), categoryId);
        };
    }

    public static Specification<Product> hasStatus(ProductStatus status) {
        return (root, _, cb) -> {
            if (status == null) {
                return cb.notEqual(root.get("status"), ProductStatus.INACTIVE);
            }
            return cb.equal(root.get("status"), status);
        };
    }

    public static Specification<Product> hasMinPrice(BigDecimal minPrice) {
        return (root, _, cb) -> {
            if (minPrice == null) {
                return null;
            }
            return cb.greaterThanOrEqualTo(root.get("price"), minPrice);
        };
    }

    public static Specification<Product> hasMaxPrice(BigDecimal maxPrice) {
        return (root, _, cb) -> {
            if (maxPrice == null) {
                return null;
            }
            return cb.lessThanOrEqualTo(root.get("price"), maxPrice);
        };
    }
}
