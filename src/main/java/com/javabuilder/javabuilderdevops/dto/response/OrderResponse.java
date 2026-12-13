package com.javabuilder.javabuilderdevops.dto.response;

import com.javabuilder.javabuilderdevops.common.OrderStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponse {
    private String id;
    private String orderCode;
    private String userId;
    private BigDecimal totalAmount;
    private OrderStatus status;
    private String note;
    private String confirmedBy;
    private Instant confirmedAt;
    private Instant createdAt;
    private List<OrderItemResponse> items;
}
