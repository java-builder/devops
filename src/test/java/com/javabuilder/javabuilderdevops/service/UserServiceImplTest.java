package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.common.RoleName;
import com.javabuilder.javabuilderdevops.common.UserStatus;
import com.javabuilder.javabuilderdevops.dto.request.AssignRolesRequest;
import com.javabuilder.javabuilderdevops.dto.request.CreateUserRequest;
import com.javabuilder.javabuilderdevops.dto.response.CreateUserResponse;
import com.javabuilder.javabuilderdevops.dto.response.UserDetailsResponse;
import com.javabuilder.javabuilderdevops.entity.Role;
import com.javabuilder.javabuilderdevops.entity.User;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.mapper.UserMapper;
import com.javabuilder.javabuilderdevops.repository.RoleRepository;
import com.javabuilder.javabuilderdevops.repository.UserRepository;
import com.javabuilder.javabuilderdevops.service.impl.UserServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RoleService roleService;

    @Mock
    private MailService mailService;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    @DisplayName("createUser encodes password, assigns USER role, saves user, and sends welcome email")
    void createUser_success() {
        CreateUserRequest request = new CreateUserRequest("new@lazamart.com", "secret123", "New User");
        User mappedUser = User.builder()
                .email("new@lazamart.com")
                .displayName("New User")
                .userHasRoles(new ArrayList<>())
                .build();
        Role userRole = Role.builder().id("role-user").name("USER").build();
        CreateUserResponse expectedResponse = CreateUserResponse.builder()
                .email("new@lazamart.com")
                .displayName("New User")
                .build();

        when(userMapper.toUser(request)).thenReturn(mappedUser);
        when(passwordEncoder.encode("secret123")).thenReturn("encoded-pw");
        when(roleService.getRoleByName(RoleName.USER)).thenReturn(userRole);
        when(userRepository.save(mappedUser)).thenReturn(mappedUser);
        when(userMapper.toCreateUserResponse(mappedUser)).thenReturn(expectedResponse);

        CreateUserResponse response = userService.createUser(request);

        assertThat(response.getEmail()).isEqualTo("new@lazamart.com");
        assertThat(mappedUser.getPassword()).isEqualTo("encoded-pw");
        assertThat(mappedUser.getUserHasRoles()).hasSize(1);
        verify(mailService).sendEmailTemplate(
                eq("new@lazamart.com"),
                eq("Chào mừng đến với LazaMart!"),
                eq("New User"),
                eq("welcome-onboard")
        );
    }

    @Test
    @DisplayName("createUser throws USER_EXISTED when email violates unique constraint")
    void createUser_duplicateEmail_throwsUserExisted() {
        CreateUserRequest request = new CreateUserRequest("dup@lazamart.com", "secret123", "Dup User");
        User mappedUser = User.builder().email("dup@lazamart.com").userHasRoles(new ArrayList<>()).build();
        Role userRole = Role.builder().id("role-user").name("USER").build();

        when(userMapper.toUser(request)).thenReturn(mappedUser);
        when(passwordEncoder.encode("secret123")).thenReturn("encoded-pw");
        when(roleService.getRoleByName(RoleName.USER)).thenReturn(userRole);
        when(userRepository.save(mappedUser)).thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.USER_EXISTED);

        verify(mailService, never()).sendEmailTemplate(any(), any(), any(), any());
    }

    @Test
    @DisplayName("assignRoles replaces existing roles with requested roles")
    void assignRoles_success() {
        User user = User.builder()
                .id("u-1")
                .email("u1@lazamart.com")
                .userHasRoles(new ArrayList<>())
                .build();
        Role staffRole = Role.builder().id("r-staff").name("STAFF").build();
        AssignRolesRequest request = new AssignRolesRequest(List.of("STAFF"));
        UserDetailsResponse expected = UserDetailsResponse.builder()
                .id("u-1")
                .email("u1@lazamart.com")
                .roles(List.of("STAFF"))
                .build();

        when(userRepository.findByIdIncludingRoles("u-1")).thenReturn(Optional.of(user));
        when(roleRepository.findAllByNameIn(List.of("STAFF"))).thenReturn(List.of(staffRole));
        when(userMapper.toUserDetailsResponse(user)).thenReturn(expected);

        UserDetailsResponse result = userService.assignRoles("u-1", request);

        assertThat(result.getRoles()).containsExactly("STAFF");
        assertThat(user.getUserHasRoles()).hasSize(1);
        verify(userRepository).flush();
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("assignRoles throws ROLE_NOT_EXISTED when no valid role is found")
    void assignRoles_invalidRole_throwsRoleNotExisted() {
        User user = User.builder().id("u-1").userHasRoles(new ArrayList<>()).build();
        when(userRepository.findByIdIncludingRoles("u-1")).thenReturn(Optional.of(user));
        when(roleRepository.findAllByNameIn(List.of("UNKNOWN"))).thenReturn(List.of());

        assertThatThrownBy(() -> userService.assignRoles("u-1", new AssignRolesRequest(List.of("UNKNOWN"))))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ROLE_NOT_EXISTED);
    }

    @Test
    @DisplayName("deleteUser performs soft delete by setting status to DELETED")
    void deleteUser_setsStatusDeleted() {
        User user = User.builder().id("u-1").status(UserStatus.ACTIVE).build();
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));

        userService.deleteUser("u-1");

        assertThat(user.getStatus()).isEqualTo(UserStatus.DELETED);
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("myInfo throws USER_NOT_EXISTED when user does not exist")
    void myInfo_notFound_throwsUserNotExisted() {
        when(userRepository.findByIdIncludingRoles("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.myInfo("missing"))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.USER_NOT_EXISTED);
    }
}
