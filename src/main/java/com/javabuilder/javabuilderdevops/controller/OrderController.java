package com.javabuilder.javabuilderdevops.controller;

import com.javabuilder.javabuilderdevops.common.PermissionCode;
import com.javabuilder.javabuilderdevops.dto.request.CreateOrderRequest;
import com.javabuilder.javabuilderdevops.dto.response.ApiResponse;
import com.javabuilder.javabuilderdevops.dto.response.OrderResponse;
import com.javabuilder.javabuilderdevops.dto.response.PageResponse;
import com.javabuilder.javabuilderdevops.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ApiResponse<OrderResponse> createOrder(@AuthenticationPrincipal Jwt jwt,
                                                  @RequestBody @Valid CreateOrderRequest request) {
        var data = orderService.createOrder(jwt.getSubject(), request);
        return ApiResponse.<OrderResponse>builder()
                .status(HttpStatus.CREATED.value())
                .data(data)
                .build();
    }

    @GetMapping("/my-orders")
    public ApiResponse<PageResponse<OrderResponse>> getMyOrders(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        var data = orderService.getMyOrders(jwt.getSubject(), page, size);
        return ApiResponse.<PageResponse<OrderResponse>>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    @GetMapping
    public ApiResponse<PageResponse<OrderResponse>> getAllOrders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        var data = orderService.getAllOrders(page, size);
        return ApiResponse.<PageResponse<OrderResponse>>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> getOrderById(@PathVariable String id,
                                                   @AuthenticationPrincipal Jwt jwt,
                                                   Authentication authentication) {
        boolean canReadAll = hasAuthority(authentication, "ROLE_ADMIN", PermissionCode.Constants.ORDER_READ);
        var data = orderService.getOrderById(id, jwt.getSubject(), canReadAll);
        return ApiResponse.<OrderResponse>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    @PatchMapping("/{id}/confirm")
    public ApiResponse<OrderResponse> confirmOrder(@PathVariable String id,
                                                   @AuthenticationPrincipal Jwt jwt) {
        var data = orderService.confirmOrder(id, jwt.getSubject());
        return ApiResponse.<OrderResponse>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    @PatchMapping("/{id}/cancel")
    public ApiResponse<OrderResponse> cancelOrder(@PathVariable String id,
                                                  @AuthenticationPrincipal Jwt jwt,
                                                  Authentication authentication) {
        boolean canCancelAny = hasAuthority(authentication, "ROLE_ADMIN", PermissionCode.Constants.ORDER_CANCEL);
        var data = orderService.cancelOrder(id, jwt.getSubject(), canCancelAny);
        return ApiResponse.<OrderResponse>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    @PatchMapping("/{id}/refund")
    public ApiResponse<OrderResponse> refundOrder(@PathVariable String id) {
        var data = orderService.refundOrder(id);
        return ApiResponse.<OrderResponse>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }

    private boolean hasAuthority(Authentication authentication, String... authorities) {
        return authentication.getAuthorities().stream()
                .anyMatch(granted -> {
                    for (String authority : authorities) {
                        if (authority.equals(granted.getAuthority())) {
                            return true;
                        }
                    }
                    return false;
                });
    }
}
