package com.javabuilder.javabuilderdevops.mapper;

import com.javabuilder.javabuilderdevops.dto.response.OrderItemResponse;
import com.javabuilder.javabuilderdevops.dto.response.OrderResponse;
import com.javabuilder.javabuilderdevops.entity.Order;
import com.javabuilder.javabuilderdevops.entity.OrderItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class OrderMapper {

    public OrderItemResponse toOrderItemResponse(OrderItem item) {
        BigDecimal subTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return OrderItemResponse.builder()
                .productId(item.getProduct().getId())
                .sku(item.getProduct().getSku())
                .productName(item.getProduct().getName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subTotal(subTotal)
                .build();
    }

    public OrderResponse toOrderResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getOrderItems().stream()
                .map(this::toOrderItemResponse)
                .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .userId(order.getUser().getId())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus())
                .note(order.getNote())
                .confirmedBy(order.getConfirmedBy())
                .confirmedAt(order.getConfirmedAt())
                .createdAt(order.getCreatedAt())
                .items(itemResponses)
                .build();
    }

    public List<OrderResponse> toOrderResponseList(List<Order> orders) {
        return orders.stream()
                .map(this::toOrderResponse)
                .toList();
    }
}
