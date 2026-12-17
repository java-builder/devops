package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.common.OrderStatus;
import com.javabuilder.javabuilderdevops.common.PermissionCode;
import com.javabuilder.javabuilderdevops.common.ProductStatus;
import com.javabuilder.javabuilderdevops.dto.request.CreateOrderRequest;
import com.javabuilder.javabuilderdevops.dto.request.OrderItemRequest;
import com.javabuilder.javabuilderdevops.dto.response.OrderResponse;
import com.javabuilder.javabuilderdevops.dto.response.PageResponse;
import com.javabuilder.javabuilderdevops.entity.Order;
import com.javabuilder.javabuilderdevops.entity.OrderItem;
import com.javabuilder.javabuilderdevops.entity.Product;
import com.javabuilder.javabuilderdevops.entity.User;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.mapper.OrderMapper;
import com.javabuilder.javabuilderdevops.repository.OrderRepository;
import com.javabuilder.javabuilderdevops.repository.ProductRepository;
import com.javabuilder.javabuilderdevops.repository.UserRepository;
import com.javabuilder.javabuilderdevops.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.javabuilder.javabuilderdevops.configuration.RedisConfiguration.PRODUCTS_CACHE;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "ORDER-SERVICE")
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderMapper orderMapper;

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.ORDER_CREATE + "')")
    @CacheEvict(value = PRODUCTS_CACHE, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public OrderResponse createOrder(String userId, CreateOrderRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        List<String> productIds = request.items().stream()
                .map(OrderItemRequest::productId)
                .distinct()
                .toList();

        Map<String, Product> productMap = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        Order order = Order.builder()
                .orderCode(generateOrderCode())
                .user(user)
                .note(request.note())
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemReq : request.items()) {
            Product product = productMap.get(itemReq.productId());
            if (product == null) {
                log.warn("Create order failed: productId={} not found", itemReq.productId());
                throw new AppException(ErrorCode.PRODUCT_NOT_EXISTED);
            }
            if (product.getStatus() != ProductStatus.ACTIVE) {
                log.warn("Create order failed: productId={} is unavailable, status={}", product.getId(), product.getStatus());
                throw new AppException(ErrorCode.PRODUCT_UNAVAILABLE);
            }
            if (product.getStockQuantity() < itemReq.quantity()) {
                log.warn("Create order failed: insufficient stock for productId={}, requested={}, available={}",
                        product.getId(), itemReq.quantity(), product.getStockQuantity());
                throw new AppException(ErrorCode.INSUFFICIENT_STOCK);
            }

            int remainingStock = product.getStockQuantity() - itemReq.quantity();
            product.setStockQuantity(remainingStock);
            if (remainingStock == 0) {
                product.setStatus(ProductStatus.OUT_OF_STOCK);
            }

            order.addItem(product, itemReq.quantity());
            totalAmount = totalAmount.add(
                    product.getPrice().multiply(BigDecimal.valueOf(itemReq.quantity()))
            );
        }

        order.setTotalAmount(totalAmount);
        productRepository.saveAll(productMap.values());
        orderRepository.save(order);

        log.info("Created order {} for user {}", order.getOrderCode(), userId);
        return orderMapper.toOrderResponse(order);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.ORDER_READ_OWN + "')")
    @Transactional(readOnly = true)
    @Override
    public PageResponse<OrderResponse> getMyOrders(String userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<String> idPage = orderRepository.findOrderIdsByUserId(userId, pageable);
        return buildOrderPageResponse(idPage, page, pageable.getPageSize());
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.ORDER_READ + "')")
    @Transactional(readOnly = true)
    @Override
    public PageResponse<OrderResponse> getAllOrders(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<String> idPage = orderRepository.findAllOrderIds(pageable);
        return buildOrderPageResponse(idPage, page, pageable.getPageSize());
    }

    private PageResponse<OrderResponse> buildOrderPageResponse(Page<String> idPage, int currentPage, int pageSize) {
        List<String> ids = idPage.getContent();
        if (ids.isEmpty()) {
            return PageResponse.<OrderResponse>builder()
                    .currentPage(currentPage)
                    .pageSize(pageSize)
                    .totalPages(idPage.getTotalPages())
                    .totalElements(idPage.getTotalElements())
                    .build();
        }

        Map<String, Order> orderMap = orderRepository.findAllByIdInIncludingItems(ids).stream()
                .collect(Collectors.toMap(Order::getId, Function.identity()));

        List<Order> orderedList = ids.stream()
                .map(orderMap::get)
                .toList();

        return PageResponse.<OrderResponse>builder()
                .currentPage(currentPage)
                .pageSize(pageSize)
                .totalPages(idPage.getTotalPages())
                .totalElements(idPage.getTotalElements())
                .data(orderMapper.toOrderResponseList(orderedList))
                .build();
    }

    @Transactional(readOnly = true)
    @Override
    public OrderResponse getOrderById(String orderId, String currentUserId, boolean canReadAll) {
        Order order = orderRepository.findByIdIncludingItems(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_EXISTED));

        if (!canReadAll && !order.getUser().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        return orderMapper.toOrderResponse(order);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.ORDER_CONFIRM + "')")
    @Transactional(rollbackFor = Exception.class)
    @Override
    public OrderResponse confirmOrder(String orderId, String confirmerId) {
        Order order = orderRepository.findByIdIncludingItems(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_EXISTED));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new AppException(ErrorCode.ORDER_STATUS_INVALID);
        }

        order.setStatus(OrderStatus.CONFIRMED);
        order.setConfirmedBy(confirmerId);
        order.setConfirmedAt(Instant.now());
        orderRepository.save(order);

        log.info("Order {} confirmed by {}", order.getOrderCode(), confirmerId);
        return orderMapper.toOrderResponse(order);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.ORDER_CANCEL + "') or hasAuthority('" + PermissionCode.Constants.ORDER_CANCEL_OWN + "')")
    @CacheEvict(value = PRODUCTS_CACHE, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public OrderResponse cancelOrder(String orderId, String currentUserId, boolean canCancelAny) {
        Order order = orderRepository.findByIdIncludingItems(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_EXISTED));

        if (!canCancelAny && !order.getUser().getId().equals(currentUserId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new AppException(ErrorCode.ORDER_STATUS_INVALID);
        }

        restoreStock(order);
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);

        log.info("Order {} cancelled by {}", order.getOrderCode(), currentUserId);
        return orderMapper.toOrderResponse(order);
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionCode.Constants.ORDER_REFUND + "')")
    @CacheEvict(value = PRODUCTS_CACHE, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public OrderResponse refundOrder(String orderId) {
        Order order = orderRepository.findByIdIncludingItems(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_EXISTED));

        if (order.getStatus() != OrderStatus.CONFIRMED && order.getStatus() != OrderStatus.COMPLETED) {
            throw new AppException(ErrorCode.ORDER_STATUS_INVALID);
        }

        restoreStock(order);
        order.setStatus(OrderStatus.REFUNDED);
        orderRepository.save(order);

        log.info("Order {} refunded", order.getOrderCode());
        return orderMapper.toOrderResponse(order);
    }

    private void restoreStock(Order order) {
        for (OrderItem item : order.getOrderItems()) {
            Product product = item.getProduct();
            product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
            if (product.getStatus() == ProductStatus.OUT_OF_STOCK && product.getStockQuantity() > 0) {
                product.setStatus(ProductStatus.ACTIVE);
            }
            productRepository.save(product);
        }
    }

    private String generateOrderCode() {
        return "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
