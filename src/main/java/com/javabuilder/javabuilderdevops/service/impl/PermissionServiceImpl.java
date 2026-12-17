package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.common.PermissionCode;
import com.javabuilder.javabuilderdevops.dto.request.CreatePermissionRequest;
import com.javabuilder.javabuilderdevops.dto.response.CreatePermissionResponse;
import com.javabuilder.javabuilderdevops.dto.response.PermissionResponse;
import com.javabuilder.javabuilderdevops.entity.Permission;
import com.javabuilder.javabuilderdevops.entity.Role;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.mapper.PermissionMapper;
import com.javabuilder.javabuilderdevops.repository.PermissionRepository;
import com.javabuilder.javabuilderdevops.repository.RoleRepository;
import com.javabuilder.javabuilderdevops.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.javabuilder.javabuilderdevops.configuration.RedisConfiguration.ROLE_PERMISSIONS_CACHE;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "PERMISSION-SERVICE")
public class PermissionServiceImpl implements PermissionService {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final PermissionMapper permissionMapper;

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.PERMISSION_CREATE + "')")
    @CacheEvict(value = ROLE_PERMISSIONS_CACHE, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public CreatePermissionResponse createPermission(CreatePermissionRequest request) {
        Permission permission = permissionMapper.toPermission(request);

        try {
            permissionRepository.saveAndFlush(permission);
        } catch (DataIntegrityViolationException e) {
            log.warn("Create permission failed: code={} already exists", request.code());
            throw new AppException(ErrorCode.PERMISSION_EXISTED);
        }

        List<String> assignedRoles = List.of();
        if (request.roleIds() != null && !request.roleIds().isEmpty()) {
            List<Role> roles = roleRepository.findAllById(request.roleIds());
            roles.forEach(role -> role.addPermission(permission));
            roleRepository.saveAll(roles);
            assignedRoles = roles.stream().map(Role::getName).toList();
        }

        log.info("Created permission: code={}, assignedRoles={}", permission.getCode(), assignedRoles);
        return permissionMapper.toCreatePermissionResponse(permission, assignedRoles);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.PERMISSION_READ + "')")
    @Transactional(readOnly = true)
    @Override
    public List<PermissionResponse> findAll() {
        List<Permission> permissions = permissionRepository.findAll();
        return permissionMapper.toPermissionResponseList(permissions);
    }
}
