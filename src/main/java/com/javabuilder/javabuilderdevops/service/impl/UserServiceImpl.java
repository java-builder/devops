package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.common.PermissionCode;
import com.javabuilder.javabuilderdevops.common.RoleName;
import com.javabuilder.javabuilderdevops.common.UserStatus;
import com.javabuilder.javabuilderdevops.dto.request.AssignRolesRequest;
import com.javabuilder.javabuilderdevops.dto.request.CreateUserRequest;
import com.javabuilder.javabuilderdevops.dto.response.CreateUserResponse;
import com.javabuilder.javabuilderdevops.dto.response.PageResponse;
import com.javabuilder.javabuilderdevops.dto.response.UserDetailsResponse;
import com.javabuilder.javabuilderdevops.entity.Role;
import com.javabuilder.javabuilderdevops.entity.User;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.mapper.UserMapper;
import com.javabuilder.javabuilderdevops.repository.RoleRepository;
import com.javabuilder.javabuilderdevops.repository.UserRepository;
import com.javabuilder.javabuilderdevops.service.MailService;
import com.javabuilder.javabuilderdevops.service.RoleService;
import com.javabuilder.javabuilderdevops.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "USER-SERVICE")
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleService roleService;
    private final MailService mailService;
    private final UserMapper userMapper;

    @Override
    public CreateUserResponse createUser(CreateUserRequest request) {
        log.info("Creating user with email={}", request.email());
        User user = userMapper.toUser(request);
        user.setPassword(passwordEncoder.encode(request.password()));

        Role defaultRole = roleService.getRoleByName(RoleName.USER);
        user.addRole(defaultRole);

        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            log.warn("Create user failed: email={} already exists", request.email());
            throw new AppException(ErrorCode.USER_EXISTED);
        }

        log.info("Created user successfully: userId={}, email={}", user.getId(), user.getEmail());
        mailService.sendEmailTemplate(user.getEmail(), "Chào mừng đến với LazaMart!", user.getDisplayName(), "welcome-onboard");

        return userMapper.toCreateUserResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.USER_READ + "')")
    @Transactional(readOnly = true)
    @Override
    public PageResponse<UserDetailsResponse> getAllUsers(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<String> idPage = userRepository.findAllUserIds(pageable);

        List<String> ids = idPage.getContent();
        if (ids.isEmpty()) {
            return PageResponse.<UserDetailsResponse>builder()
                    .currentPage(page)
                    .pageSize(pageable.getPageSize())
                    .totalPages(idPage.getTotalPages())
                    .totalElements(idPage.getTotalElements())
                    .build();
        }

        Map<String, User> userMap = userRepository.findAllByIdInIncludingRoles(ids).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<User> orderedUsers = ids.stream()
                .map(userMap::get)
                .toList();

        return PageResponse.<UserDetailsResponse>builder()
                .currentPage(page)
                .pageSize(pageable.getPageSize())
                .totalPages(idPage.getTotalPages())
                .totalElements(idPage.getTotalElements())
                .data(userMapper.toUserDetailsResponseList(orderedUsers))
                .build();
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.USER_ASSIGN_ROLE + "')")
    @Transactional(rollbackFor = Exception.class)
    @Override
    public UserDetailsResponse assignRoles(String userId, AssignRolesRequest request) {
        User user = userRepository.findByIdIncludingRoles(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        List<Role> roles = roleRepository.findAllByNameIn(request.roleNames());
        if (roles.isEmpty()) {
            throw new AppException(ErrorCode.ROLE_NOT_EXISTED);
        }

        user.getUserHasRoles().clear();
        userRepository.flush();

        roles.forEach(user::addRole);
        userRepository.save(user);

        log.info("Assigned roles {} to user {}", request.roleNames(), userId);
        return userMapper.toUserDetailsResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.USER_DELETE + "')")
    @Override
    public void deleteUser(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Delete user failed: userId={} not found", id);
                    return new AppException(ErrorCode.USER_NOT_EXISTED);
                });
        user.setStatus(UserStatus.DELETED);
        userRepository.save(user);
        log.info("Soft-deleted user: userId={}, email={}", user.getId(), user.getEmail());
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.USER_READ_PROFILE + "')")
    @Transactional(readOnly = true)
    @Override
    public UserDetailsResponse myInfo(String userId) {
        return userRepository.findByIdIncludingRoles(userId)
                .map(userMapper::toUserDetailsResponse)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
    }
}
