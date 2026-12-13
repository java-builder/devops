package com.javabuilder.javabuilderdevops.controller;

import com.javabuilder.javabuilderdevops.dto.request.PaymentInitRequest;
import com.javabuilder.javabuilderdevops.dto.response.ApiResponse;
import com.javabuilder.javabuilderdevops.dto.response.PaymentInitResponse;
import com.javabuilder.javabuilderdevops.service.PaymentService;
import com.javabuilder.javabuilderdevops.util.HttpUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initiate")
    public ApiResponse<PaymentInitResponse> initiatePayment(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody @Valid PaymentInitRequest request,
            HttpServletRequest httpRequest) {
        String clientIp = HttpUtils.getClientIpAddress(httpRequest);
        var data = paymentService.initiatePayment(jwt.getSubject(), request, clientIp);
        return ApiResponse.<PaymentInitResponse>builder()
                .status(HttpStatus.OK.value())
                .data(data)
                .build();
    }
}
