package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.common.PermissionCode;
import com.javabuilder.javabuilderdevops.dto.request.CreateCategoryRequest;
import com.javabuilder.javabuilderdevops.dto.response.CategoryResponse;
import com.javabuilder.javabuilderdevops.entity.Category;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.mapper.CategoryMapper;
import com.javabuilder.javabuilderdevops.repository.CategoryRepository;
import com.javabuilder.javabuilderdevops.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.javabuilder.javabuilderdevops.configuration.RedisConfiguration.CATEGORIES_CACHE;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "CATEGORY-SERVICE")
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @Cacheable(value = CATEGORIES_CACHE, key = "'all'")
    @Transactional(readOnly = true)
    @Override
    public List<CategoryResponse> getAllCategories() {
        return categoryMapper.toCategoryResponseList(categoryRepository.findAll());
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.CATEGORY_CREATE + "')")
    @CacheEvict(value = CATEGORIES_CACHE, allEntries = true)
    @Override
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        Category category = categoryMapper.toCategory(request);

        try {
            categoryRepository.save(category);
        } catch (DataIntegrityViolationException e) {
            log.warn("Create category failed: name={} already exists", request.name());
            throw new AppException(ErrorCode.CATEGORY_EXISTED);
        }

        log.info("Created category: id={}, name={}", category.getId(), category.getName());
        return categoryMapper.toCategoryResponse(category);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.CATEGORY_DELETE + "')")
    @CacheEvict(value = CATEGORIES_CACHE, allEntries = true)
    @Override
    public void deleteCategory(String id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Delete category failed: categoryId={} not found", id);
                    return new AppException(ErrorCode.CATEGORY_NOT_EXISTED);
                });
        categoryRepository.delete(category);
        log.info("Deleted category: id={}, name={}", category.getId(), category.getName());
    }
}
