package com.javabuilder.javabuilderdevops.controller;

import com.javabuilder.javabuilderdevops.dto.request.CreatePermissionRequest;
import com.javabuilder.javabuilderdevops.dto.response.ApiResponse;
import com.javabuilder.javabuilderdevops.dto.response.CreatePermissionResponse;
import com.javabuilder.javabuilderdevops.dto.response.PermissionResponse;
import com.javabuilder.javabuilderdevops.service.PermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/permissions")
public class PermissionController {

    private final PermissionService permissionService;

    @PostMapping
    public ApiResponse<CreatePermissionResponse> createPermission(@RequestBody @Valid CreatePermissionRequest request) {
        var data = permissionService.createPermission(request);
        return ApiResponse.<CreatePermissionResponse>builder()
                .status(HttpStatus.CREATED.value())
                .data(data)
                .build();
    }

    @GetMapping
    public ApiResponse<List<PermissionResponse>> findAll() {
        var data = permissionService.findAll();
        return ApiResponse.<List<PermissionResponse>>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }
}
