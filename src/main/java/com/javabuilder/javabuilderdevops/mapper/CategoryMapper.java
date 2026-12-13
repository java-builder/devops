package com.javabuilder.javabuilderdevops.mapper;

import com.javabuilder.javabuilderdevops.dto.request.CreateCategoryRequest;
import com.javabuilder.javabuilderdevops.dto.response.CategoryResponse;
import com.javabuilder.javabuilderdevops.entity.Category;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Component
public class CategoryMapper {

    public Category toCategory(CreateCategoryRequest request) {
        String slug = (request.slug() != null && !request.slug().isBlank())
                ? request.slug().trim().toLowerCase(Locale.ROOT)
                : request.name().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");

        return Category.builder()
                .name(request.name().trim())
                .slug(slug)
                .description(request.description())
                .build();
    }

    public CategoryResponse toCategoryResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .slug(category.getSlug())
                .description(category.getDescription())
                .build();
    }

    public List<CategoryResponse> toCategoryResponseList(List<Category> categories) {
        return categories.stream()
                .map(this::toCategoryResponse)
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
