package com.javabuilder.javabuilderdevops.controller;

import com.javabuilder.javabuilderdevops.dto.request.AssignPermissionRequest;
import com.javabuilder.javabuilderdevops.dto.request.CreateRoleRequest;
import com.javabuilder.javabuilderdevops.dto.response.ApiResponse;
import com.javabuilder.javabuilderdevops.dto.response.AssignPermissionResponse;
import com.javabuilder.javabuilderdevops.dto.response.CreateRoleResponse;
import com.javabuilder.javabuilderdevops.dto.response.RoleDetailResponse;
import com.javabuilder.javabuilderdevops.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/roles")
public class RoleController {

    private final RoleService roleService;

    @PostMapping
    public ApiResponse<CreateRoleResponse> createRole(@RequestBody @Valid CreateRoleRequest request) {
        var data = roleService.createRole(request);
        return ApiResponse.<CreateRoleResponse>builder()
                .status(HttpStatus.CREATED.value())
                .data(data)
                .build();
    }

    @GetMapping
    public ApiResponse<List<RoleDetailResponse>> getAllRoles() {
        var data = roleService.getAllRoles();
        return ApiResponse.<List<RoleDetailResponse>>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    @PutMapping("/{id}")
    public ApiResponse<AssignPermissionResponse> assignPermission(@PathVariable String id, @RequestBody @Valid AssignPermissionRequest request) {
        var data = roleService.assignPermission(id, request);
        return ApiResponse.<AssignPermissionResponse>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }
}
