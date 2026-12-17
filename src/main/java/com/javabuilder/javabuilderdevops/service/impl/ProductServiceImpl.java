package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.common.PermissionCode;
import com.javabuilder.javabuilderdevops.common.ProductStatus;
import com.javabuilder.javabuilderdevops.dto.request.CreateProductRequest;
import com.javabuilder.javabuilderdevops.dto.request.UpdateProductRequest;
import com.javabuilder.javabuilderdevops.dto.response.PageResponse;
import com.javabuilder.javabuilderdevops.dto.response.ProductResponse;
import com.javabuilder.javabuilderdevops.entity.Category;
import com.javabuilder.javabuilderdevops.entity.Product;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.mapper.ProductMapper;
import com.javabuilder.javabuilderdevops.repository.CategoryRepository;
import com.javabuilder.javabuilderdevops.repository.ProductRepository;
import com.javabuilder.javabuilderdevops.repository.specification.ProductSpecification;
import com.javabuilder.javabuilderdevops.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static com.javabuilder.javabuilderdevops.configuration.RedisConfiguration.PRODUCTS_CACHE;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "PRODUCT-SERVICE")
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    @Cacheable(
            value = PRODUCTS_CACHE,
            key = "#page + ':' + #size + ':' + #keyword + ':' + #categoryId + ':' + #status + ':' + #minPrice + ':' + #maxPrice"
    )
    @Transactional(readOnly = true)
    @Override
    public PageResponse<ProductResponse> getAllProducts(
            int page,
            int size,
            String keyword,
            String categoryId,
            ProductStatus status,
            BigDecimal minPrice,
            BigDecimal maxPrice
    ) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<Product> spec = Specification.allOf(
                ProductSpecification.hasKeyword(keyword),
                ProductSpecification.hasCategoryId(categoryId),
                ProductSpecification.hasStatus(status),
                ProductSpecification.hasMinPrice(minPrice),
                ProductSpecification.hasMaxPrice(maxPrice)
        );

        Page<Product> productPage = productRepository.findAll(spec, pageable);
        List<ProductResponse> data = productMapper.toProductResponseList(productPage.getContent());

        return PageResponse.<ProductResponse>builder()
                .currentPage(page)
                .pageSize(pageable.getPageSize())
                .totalPages(productPage.getTotalPages())
                .totalElements(productPage.getTotalElements())
                .data(data)
                .build();
    }

    @Cacheable(value = PRODUCTS_CACHE, key = "#id")
    @Transactional(readOnly = true)
    @Override
    public ProductResponse getProductById(String id) {
        return productRepository.findDetailById(id)
                .map(productMapper::toProductResponse)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_EXISTED));
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.PRODUCT_CREATE + "')")
    @CacheEvict(value = PRODUCTS_CACHE, allEntries = true)
    @Override
    public ProductResponse createProduct(CreateProductRequest request) {
        Product product = productMapper.toProduct(request);

        if (request.categoryId() != null && !request.categoryId().isBlank()) {
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_EXISTED));
            product.setCategory(category);
        }

        try {
            productRepository.save(product);
        } catch (DataIntegrityViolationException e) {
            log.warn("Create product failed: sku={} already exists", request.sku());
            throw new AppException(ErrorCode.PRODUCT_EXISTED);
        }

        log.info("Created product: id={}, sku={}, price={}, stock={}",
                product.getId(), product.getSku(), product.getPrice(), product.getStockQuantity());
        return productMapper.toProductResponse(product);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.PRODUCT_UPDATE + "')")
    @CacheEvict(value = PRODUCTS_CACHE, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public ProductResponse updateProduct(String id, UpdateProductRequest request) {
        Product product = productRepository.findDetailById(id)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_EXISTED));

        if (request.name() != null && !request.name().isBlank()) {
            product.setName(request.name());
        }
        if (request.description() != null) {
            product.setDescription(request.description());
        }
        if (request.thumbnail() != null) {
            product.setThumbnail(request.thumbnail());
        }
        if (request.price() != null) {
            product.setPrice(request.price());
        }
        if (request.stockQuantity() != null) {
            product.setStockQuantity(request.stockQuantity());
            if (product.getStatus() != ProductStatus.INACTIVE) {
                product.setStatus(request.stockQuantity() > 0 ? ProductStatus.ACTIVE : ProductStatus.OUT_OF_STOCK);
            }
        }
        if (request.status() != null) {
            product.setStatus(request.status());
        }
        if (request.categoryId() != null) {
            if (request.categoryId().isBlank()) {
                product.setCategory(null);
            } else {
                Category category = categoryRepository.findById(request.categoryId())
                        .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_EXISTED));
                product.setCategory(category);
            }
        }

        productRepository.save(product);
        log.info("Updated product: id={}, sku={}, price={}, stock={}, status={}",
                product.getId(), product.getSku(), product.getPrice(), product.getStockQuantity(), product.getStatus());
        return productMapper.toProductResponse(product);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.PRODUCT_DELETE + "')")
    @CacheEvict(value = PRODUCTS_CACHE, allEntries = true)
    @Override
    public void deleteProduct(String id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Delete product failed: productId={} not found", id);
                    return new AppException(ErrorCode.PRODUCT_NOT_EXISTED);
                });
        product.setStatus(ProductStatus.INACTIVE);
        productRepository.save(product);
        log.info("Soft-deleted product: id={}, sku={}", product.getId(), product.getSku());
    }
}
