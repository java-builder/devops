package com.javabuilder.javabuilderdevops.controller;

import com.javabuilder.javabuilderdevops.dto.request.AssignRolesRequest;
import com.javabuilder.javabuilderdevops.dto.request.CreateUserRequest;
import com.javabuilder.javabuilderdevops.dto.response.ApiResponse;
import com.javabuilder.javabuilderdevops.dto.response.CreateUserResponse;
import com.javabuilder.javabuilderdevops.dto.response.PageResponse;
import com.javabuilder.javabuilderdevops.dto.response.UserDetailsResponse;
import com.javabuilder.javabuilderdevops.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    @PostMapping
    public ApiResponse<CreateUserResponse> createUser(@RequestBody @Valid CreateUserRequest request) {
        var data = userService.createUser(request);
        return ApiResponse.<CreateUserResponse>builder()
                .status(HttpStatus.CREATED.value())
                .data(data)
                .build();
    }

    @GetMapping
    public ApiResponse<PageResponse<UserDetailsResponse>> getAllUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        var data = userService.getAllUsers(page, size);
        return ApiResponse.<PageResponse<UserDetailsResponse>>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    @PutMapping("/{id}/roles")
    public ApiResponse<UserDetailsResponse> assignRoles(
            @PathVariable String id,
            @RequestBody @Valid AssignRolesRequest request) {
        var data = userService.assignRoles(id, request);
        return ApiResponse.<UserDetailsResponse>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable String id) {
        userService.deleteUser(id);
        return ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("User deleted successfully")
                .build();
    }

    @GetMapping("/my-info")
    public ApiResponse<UserDetailsResponse> myInfo(@AuthenticationPrincipal Jwt jwt) {
        var data = userService.myInfo(jwt.getSubject());
        return ApiResponse.<UserDetailsResponse>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }
}
