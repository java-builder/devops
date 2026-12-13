package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.dto.request.CreatePermissionRequest;
import com.javabuilder.javabuilderdevops.dto.response.CreatePermissionResponse;
import com.javabuilder.javabuilderdevops.dto.response.PermissionResponse;

import java.util.List;

public interface PermissionService {

    CreatePermissionResponse createPermission(CreatePermissionRequest request);

    List<PermissionResponse> findAll();
}
