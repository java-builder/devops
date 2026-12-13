package com.javabuilder.javabuilderdevops.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CreateOrderRequest(
        @NotEmpty(message = "Order items must not be empty")
        List<@Valid OrderItemRequest> items,

        String note
) {
}
