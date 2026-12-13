package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.dto.request.CreateCategoryRequest;
import com.javabuilder.javabuilderdevops.dto.response.CategoryResponse;

import java.util.List;

public interface CategoryService {

    List<CategoryResponse> getAllCategories();

    CategoryResponse createCategory(CreateCategoryRequest request);

    void deleteCategory(String id);
}
