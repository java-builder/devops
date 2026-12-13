package com.javabuilder.javabuilderdevops.dto.request;

import com.javabuilder.javabuilderdevops.common.PaymentGateway;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PaymentInitRequest(
        @NotBlank(message = "Order code cannot be blank")
        String orderCode,

        @NotNull(message = "Payment gateway cannot be null")
        PaymentGateway paymentGateway
) {
}
