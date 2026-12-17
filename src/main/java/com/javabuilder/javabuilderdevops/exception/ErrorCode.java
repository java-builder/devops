package com.javabuilder.javabuilderdevops.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INTERNAL_SERVER_ERROR(500, "Internal server error", HttpStatus.INTERNAL_SERVER_ERROR),
    UNAUTHORIZED(401, "Token invalid", HttpStatus.UNAUTHORIZED),
    FORBIDDEN(403, "Access denied", HttpStatus.FORBIDDEN),
    TOKEN_EXPIRED(401, "Token expired", HttpStatus.UNAUTHORIZED),
    REFRESH_TOKEN_IS_BLANK(400, "Refresh token is blank", HttpStatus.BAD_REQUEST),
    GENERATE_TOKEN_FAILED(500, "Generate token failed", HttpStatus.INTERNAL_SERVER_ERROR),
    USER_EXISTED(409, "User already existed", HttpStatus.CONFLICT),
    USER_NOT_EXISTED(404, "User not existed", HttpStatus.NOT_FOUND),
    PERMISSION_EXISTED(409, "Permission already existed", HttpStatus.CONFLICT),
    ROLE_EXISTED(409, "Role already existed", HttpStatus.CONFLICT),
    ROLE_NOT_EXISTED(404, "Role not existed", HttpStatus.NOT_FOUND),
    PRODUCT_EXISTED(409, "Product SKU already existed", HttpStatus.CONFLICT),
    PRODUCT_NOT_EXISTED(404, "Product not existed", HttpStatus.NOT_FOUND),
    CATEGORY_EXISTED(409, "Category already existed", HttpStatus.CONFLICT),
    CATEGORY_NOT_EXISTED(404, "Category not existed", HttpStatus.NOT_FOUND),
    PRODUCT_UNAVAILABLE(400, "Product is not available for purchase", HttpStatus.BAD_REQUEST),
    INSUFFICIENT_STOCK(400, "Insufficient product stock", HttpStatus.BAD_REQUEST),
    ORDER_NOT_EXISTED(404, "Order not existed", HttpStatus.NOT_FOUND),
    ORDER_STATUS_INVALID(400, "Invalid order status transition", HttpStatus.BAD_REQUEST),
    PAYMENT_GATEWAY_NOT_SUPPORTED(400, "Payment gateway is not supported", HttpStatus.BAD_REQUEST),
    PAYMENT_AMOUNT_MISMATCH(400, "Payment amount mismatch", HttpStatus.BAD_REQUEST),
    PAYMENT_ALREADY_COMPLETED(400, "Order has already been paid", HttpStatus.BAD_REQUEST),
    STRIPE_INTEGRATION_FAILED(502, "Stripe payment integration failed", HttpStatus.BAD_GATEWAY),
    VNPAY_INTEGRATION_FAILED(502, "VNPay payment integration failed", HttpStatus.BAD_GATEWAY),
    ;

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;
}
