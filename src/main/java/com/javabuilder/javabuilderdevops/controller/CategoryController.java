package com.javabuilder.javabuilderdevops.controller;

import com.javabuilder.javabuilderdevops.dto.request.CreateCategoryRequest;
import com.javabuilder.javabuilderdevops.dto.response.ApiResponse;
import com.javabuilder.javabuilderdevops.dto.response.CategoryResponse;
import com.javabuilder.javabuilderdevops.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ApiResponse<List<CategoryResponse>> getAllCategories() {
        var data = categoryService.getAllCategories();
        return ApiResponse.<List<CategoryResponse>>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    @PostMapping
    public ApiResponse<CategoryResponse> createCategory(@RequestBody @Valid CreateCategoryRequest request) {
        var data = categoryService.createCategory(request);
        return ApiResponse.<CategoryResponse>builder()
                .status(HttpStatus.CREATED.value())
                .data(data)
                .build();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable String id) {
        categoryService.deleteCategory(id);
        return ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Category deleted successfully")
                .build();
    }
}
