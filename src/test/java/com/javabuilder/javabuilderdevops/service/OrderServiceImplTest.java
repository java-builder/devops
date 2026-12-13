package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.common.OrderStatus;
import com.javabuilder.javabuilderdevops.common.ProductStatus;
import com.javabuilder.javabuilderdevops.dto.request.CreateOrderRequest;
import com.javabuilder.javabuilderdevops.dto.request.OrderItemRequest;
import com.javabuilder.javabuilderdevops.dto.response.OrderResponse;
import com.javabuilder.javabuilderdevops.entity.Order;
import com.javabuilder.javabuilderdevops.entity.Product;
import com.javabuilder.javabuilderdevops.entity.User;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.mapper.OrderMapper;
import com.javabuilder.javabuilderdevops.repository.OrderRepository;
import com.javabuilder.javabuilderdevops.repository.ProductRepository;
import com.javabuilder.javabuilderdevops.repository.UserRepository;
import com.javabuilder.javabuilderdevops.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrderMapper orderMapper;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    @DisplayName("createOrder deducts stock, marks product OUT_OF_STOCK when stock hits 0, and calculates total")
    void createOrder_success_deductsStockAndCalculatesTotal() {
        User user = User.builder().id("user-1").email("u@lazamart.com").build();
        Product product = Product.builder()
                .id("prod-1")
                .name("Mechanical Keyboard")
                .price(new BigDecimal("120.50"))
                .stockQuantity(2)
                .status(ProductStatus.ACTIVE)
                .build();

        CreateOrderRequest request = new CreateOrderRequest(
                List.of(new OrderItemRequest("prod-1", 2)),
                "Deliver ASAP"
        );

        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(productRepository.findAllById(List.of("prod-1"))).thenReturn(List.of(product));
        when(orderMapper.toOrderResponse(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            return OrderResponse.builder()
                    .orderCode(o.getOrderCode())
                    .totalAmount(o.getTotalAmount())
                    .status(o.getStatus())
                    .build();
        });

        OrderResponse response = orderService.createOrder("user-1", request);

        assertThat(product.getStockQuantity()).isZero();
        assertThat(product.getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);
        assertThat(response.getTotalAmount()).isEqualByComparingTo("241.00");
        assertThat(response.getStatus()).isEqualTo(OrderStatus.PENDING);

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        assertThat(orderCaptor.getValue().getOrderItems()).hasSize(1);
    }

    @Test
    @DisplayName("createOrder throws INSUFFICIENT_STOCK when requested quantity exceeds stock")
    void createOrder_insufficientStock_throwsException() {
        User user = User.builder().id("user-1").build();
        Product product = Product.builder()
                .id("prod-1")
                .price(new BigDecimal("50.00"))
                .stockQuantity(1)
                .status(ProductStatus.ACTIVE)
                .build();

        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(productRepository.findAllById(List.of("prod-1"))).thenReturn(List.of(product));

        assertThatThrownBy(() -> orderService.createOrder(
                "user-1",
                new CreateOrderRequest(List.of(new OrderItemRequest("prod-1", 5)), null)
        ))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INSUFFICIENT_STOCK);

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("createOrder throws PRODUCT_UNAVAILABLE when product is not ACTIVE")
    void createOrder_unavailableProduct_throwsException() {
        User user = User.builder().id("user-1").build();
        Product product = Product.builder()
                .id("prod-1")
                .price(new BigDecimal("50.00"))
                .stockQuantity(10)
                .status(ProductStatus.INACTIVE)
                .build();

        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(productRepository.findAllById(List.of("prod-1"))).thenReturn(List.of(product));

        assertThatThrownBy(() -> orderService.createOrder(
                "user-1",
                new CreateOrderRequest(List.of(new OrderItemRequest("prod-1", 1)), null)
        ))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PRODUCT_UNAVAILABLE);
    }

    @Test
    @DisplayName("cancelOrder restores stock and reactivates OUT_OF_STOCK product")
    void cancelOrder_restoresStockAndReactivatesProduct() {
        User owner = User.builder().id("user-1").build();
        Product product = Product.builder()
                .id("prod-1")
                .price(new BigDecimal("100.00"))
                .stockQuantity(0)
                .status(ProductStatus.OUT_OF_STOCK)
                .build();

        Order order = Order.builder()
                .id("ord-1")
                .orderCode("ORD-12345678")
                .user(owner)
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("200.00"))
                .build();
        order.addItem(product, 2);

        when(orderRepository.findByIdIncludingItems("ord-1")).thenReturn(Optional.of(order));
        when(orderMapper.toOrderResponse(order)).thenReturn(OrderResponse.builder().status(OrderStatus.CANCELLED).build());

        OrderResponse result = orderService.cancelOrder("ord-1", "user-1", false);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(product.getStockQuantity()).isEqualTo(2);
        assertThat(product.getStatus()).isEqualTo(ProductStatus.ACTIVE);
        verify(productRepository).save(product);
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("cancelOrder throws FORBIDDEN when non-owner without cancel-any permission tries to cancel")
    void cancelOrder_notOwner_throwsForbidden() {
        User owner = User.builder().id("user-owner").build();
        Order order = Order.builder().id("ord-1").user(owner).status(OrderStatus.PENDING).build();

        when(orderRepository.findByIdIncludingItems("ord-1")).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelOrder("ord-1", "another-user", false))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    @DisplayName("confirmOrder transitions PENDING order to CONFIRMED with confirmer metadata")
    void confirmOrder_success() {
        Order order = Order.builder()
                .id("ord-1")
                .orderCode("ORD-1111")
                .status(OrderStatus.PENDING)
                .build();

        when(orderRepository.findByIdIncludingItems("ord-1")).thenReturn(Optional.of(order));
        when(orderMapper.toOrderResponse(order)).thenReturn(
                OrderResponse.builder().status(OrderStatus.CONFIRMED).confirmedBy("staff-1").build()
        );

        OrderResponse response = orderService.confirmOrder("ord-1", "staff-1");

        assertThat(response.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getConfirmedBy()).isEqualTo("staff-1");
        assertThat(order.getConfirmedAt()).isNotNull();
    }

    @Test
    @DisplayName("refundOrder throws ORDER_STATUS_INVALID when order is still PENDING")
    void refundOrder_pendingOrder_throwsInvalidStatus() {
        Order order = Order.builder().id("ord-1").status(OrderStatus.PENDING).build();
        when(orderRepository.findByIdIncludingItems("ord-1")).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.refundOrder("ord-1"))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ORDER_STATUS_INVALID);
    }
}
