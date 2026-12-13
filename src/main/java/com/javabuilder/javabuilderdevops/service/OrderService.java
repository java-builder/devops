package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.dto.request.CreateOrderRequest;
import com.javabuilder.javabuilderdevops.dto.response.OrderResponse;
import com.javabuilder.javabuilderdevops.dto.response.PageResponse;

public interface OrderService {

    OrderResponse createOrder(String userId, CreateOrderRequest request);

    PageResponse<OrderResponse> getMyOrders(String userId, int page, int size);

    PageResponse<OrderResponse> getAllOrders(int page, int size);

    OrderResponse getOrderById(String orderId, String currentUserId, boolean canReadAll);

    OrderResponse confirmOrder(String orderId, String confirmerId);

    OrderResponse cancelOrder(String orderId, String currentUserId, boolean canCancelAny);

    OrderResponse refundOrder(String orderId);
}
