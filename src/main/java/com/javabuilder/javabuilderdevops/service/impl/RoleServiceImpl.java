package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.common.PermissionCode;
import com.javabuilder.javabuilderdevops.common.RoleName;
import com.javabuilder.javabuilderdevops.dto.request.AssignPermissionRequest;
import com.javabuilder.javabuilderdevops.dto.request.CreateRoleRequest;
import com.javabuilder.javabuilderdevops.dto.response.AssignPermissionResponse;
import com.javabuilder.javabuilderdevops.dto.response.CreateRoleResponse;
import com.javabuilder.javabuilderdevops.dto.response.RoleDetailResponse;
import com.javabuilder.javabuilderdevops.entity.Permission;
import com.javabuilder.javabuilderdevops.entity.Role;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.mapper.RoleMapper;
import com.javabuilder.javabuilderdevops.repository.PermissionRepository;
import com.javabuilder.javabuilderdevops.repository.RoleRepository;
import com.javabuilder.javabuilderdevops.service.RoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.javabuilder.javabuilderdevops.configuration.RedisConfiguration.ROLE_PERMISSIONS_CACHE;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "ROLE-SERVICE")
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RoleMapper roleMapper;

    @Override
    public Role getRoleByName(RoleName roleName) {
        return roleRepository.findByName(roleName.name())
                .orElseGet(() -> {
                    Role role = Role.builder()
                            .name(roleName.name())
                            .build();
                    roleRepository.save(role);

                    log.info("Created role: {}", roleName);
                    return role;
                });
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.ROLE_CREATE + "')")
    @Override
    public CreateRoleResponse createRole(CreateRoleRequest request) {
        Role role = roleMapper.toRole(request);

        List<Permission> permissions = request.permissionIds() == null || request.permissionIds().isEmpty()
                ? List.of()
                : permissionRepository.findAllById(request.permissionIds());

        permissions.forEach(role::addPermission);

        try {
            roleRepository.save(role);
        } catch (DataIntegrityViolationException e) {
            log.warn("Create role failed: role={} already exists", request.name());
            throw new AppException(ErrorCode.ROLE_EXISTED);
        }

        log.info("Created role: id={}, name={}, permissionsCount={}", role.getId(), role.getName(), permissions.size());
        return roleMapper.toCreateRoleResponse(role, permissions);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.ROLE_READ + "')")
    @Transactional(readOnly = true)
    @Override
    public List<RoleDetailResponse> getAllRoles() {
        List<Role> roles = roleRepository.findAllIncludingPermissions();
        return roleMapper.toRoleDetailResponseList(roles);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.ROLE_ASSIGN_PERMISSION + "')")
    @CacheEvict(value = ROLE_PERMISSIONS_CACHE, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public AssignPermissionResponse assignPermission(String roleId, AssignPermissionRequest request) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> {
                    log.warn("Assign permissions failed: roleId={} not found", roleId);
                    return new AppException(ErrorCode.ROLE_NOT_EXISTED);
                });
        List<Permission> permissions = permissionRepository.findAllByCodeIn(request.permissionCodes());

        permissions.forEach(role::addPermission);
        roleRepository.save(role);

        log.info("Assigned {} permissions to role={}", permissions.size(), role.getName());
        return roleMapper.toAssignPermissionResponse(role, permissions);
    }

    @Cacheable(value = ROLE_PERMISSIONS_CACHE, key = "#roleNames")
    @Transactional(readOnly = true)
    @Override
    public List<RoleDetailResponse> getPermissionByRoleNames(List<String> roleNames) {
        List<Role> roles = roleRepository.findPermissionByRoleNames(roleNames);
        return roleMapper.toRoleDetailResponseList(roles);
    }
}
