package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.common.ProductStatus;
import com.javabuilder.javabuilderdevops.dto.request.CreateProductRequest;
import com.javabuilder.javabuilderdevops.dto.request.UpdateProductRequest;
import com.javabuilder.javabuilderdevops.dto.response.ProductResponse;
import com.javabuilder.javabuilderdevops.entity.Category;
import com.javabuilder.javabuilderdevops.entity.Product;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.mapper.ProductMapper;
import com.javabuilder.javabuilderdevops.repository.CategoryRepository;
import com.javabuilder.javabuilderdevops.repository.ProductRepository;
import com.javabuilder.javabuilderdevops.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    @DisplayName("createProduct assigns category and returns mapped response")
    void createProduct_withCategory_success() {
        CreateProductRequest request = new CreateProductRequest(
                "SKU-001", "Wireless Mouse", "Ergonomic", "https://img/mouse.jpg",
                new BigDecimal("49.99"), 20, "cat-1"
        );
        Product product = Product.builder().sku("SKU-001").name("Wireless Mouse").build();
        Category category = Category.builder().id("cat-1").name("Electronics").build();
        ProductResponse expected = ProductResponse.builder().sku("SKU-001").categoryName("Electronics").build();

        when(productMapper.toProduct(request)).thenReturn(product);
        when(categoryRepository.findById("cat-1")).thenReturn(Optional.of(category));
        when(productRepository.save(product)).thenReturn(product);
        when(productMapper.toProductResponse(product)).thenReturn(expected);

        ProductResponse response = productService.createProduct(request);

        assertThat(response.getSku()).isEqualTo("SKU-001");
        assertThat(product.getCategory()).isEqualTo(category);
    }

    @Test
    @DisplayName("createProduct throws PRODUCT_EXISTED on duplicate SKU")
    void createProduct_duplicateSku_throwsProductExisted() {
        CreateProductRequest request = new CreateProductRequest(
                "SKU-DUP", "Keyboard", null, null, new BigDecimal("80.00"), 10, null
        );
        Product product = Product.builder().sku("SKU-DUP").build();

        when(productMapper.toProduct(request)).thenReturn(product);
        when(productRepository.save(product)).thenThrow(new DataIntegrityViolationException("duplicate sku"));

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PRODUCT_EXISTED);
    }

    @Test
    @DisplayName("updateProduct automatically sets status OUT_OF_STOCK when stock becomes 0")
    void updateProduct_zeroStock_setsOutOfStock() {
        Product product = Product.builder()
                .id("p-1")
                .name("Headset")
                .stockQuantity(5)
                .status(ProductStatus.ACTIVE)
                .build();
        UpdateProductRequest request = new UpdateProductRequest(
                "Headset Pro", null, null, new BigDecimal("99.00"), 0, null, null
        );

        when(productRepository.findDetailById("p-1")).thenReturn(Optional.of(product));
        when(productMapper.toProductResponse(product)).thenReturn(
                ProductResponse.builder().id("p-1").status(ProductStatus.OUT_OF_STOCK).build()
        );

        ProductResponse result = productService.updateProduct("p-1", request);

        assertThat(product.getName()).isEqualTo("Headset Pro");
        assertThat(product.getStockQuantity()).isZero();
        assertThat(product.getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);
        assertThat(result.getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);
        verify(productRepository).save(product);
    }

    @Test
    @DisplayName("deleteProduct soft-deletes by setting status to INACTIVE")
    void deleteProduct_setsInactive() {
        Product product = Product.builder().id("p-1").status(ProductStatus.ACTIVE).build();
        when(productRepository.findById("p-1")).thenReturn(Optional.of(product));

        productService.deleteProduct("p-1");

        assertThat(product.getStatus()).isEqualTo(ProductStatus.INACTIVE);
        verify(productRepository).save(product);
    }
}
