package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.common.Currency;
import com.javabuilder.javabuilderdevops.common.OrderStatus;
import com.javabuilder.javabuilderdevops.common.PaymentGateway;
import com.javabuilder.javabuilderdevops.common.PaymentStatus;
import com.javabuilder.javabuilderdevops.dto.request.PaymentInitRequest;
import com.javabuilder.javabuilderdevops.dto.response.PaymentGatewayResponse;
import com.javabuilder.javabuilderdevops.dto.response.PaymentInitResponse;
import com.javabuilder.javabuilderdevops.entity.Order;
import com.javabuilder.javabuilderdevops.entity.Payment;
import com.javabuilder.javabuilderdevops.entity.Product;
import com.javabuilder.javabuilderdevops.entity.User;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.repository.OrderRepository;
import com.javabuilder.javabuilderdevops.repository.PaymentRepository;
import com.javabuilder.javabuilderdevops.service.impl.PaymentServiceImpl;
import com.javabuilder.javabuilderdevops.strategy.payment.PaymentGatewayCommand;
import com.javabuilder.javabuilderdevops.strategy.payment.PaymentStrategy;
import com.javabuilder.javabuilderdevops.strategy.payment.PaymentStrategyFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PaymentStrategyFactory paymentStrategyFactory;

    @Mock
    private PaymentStrategy paymentStrategy;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    @DisplayName("initiatePayment for VNPAY converts USD order amount to VND and saves Currency.VND")
    void initiatePayment_vnpay_convertsToVnd() {
        User user = User.builder().id("user-1").build();
        Product product = Product.builder().id("p-1").name("SSD 1TB").price(new BigDecimal("100.00")).build();
        Order order = Order.builder()
                .id("ord-1")
                .orderCode("ORD-VNPAY01")
                .user(user)
                .totalAmount(new BigDecimal("100.00"))
                .currency(Currency.USD)
                .status(OrderStatus.PENDING)
                .build();
        order.addItem(product, 1);

        when(orderRepository.findByOrderCodeIncludingItems("ORD-VNPAY01")).thenReturn(Optional.of(order));
        when(paymentStrategyFactory.getPaymentStrategy(PaymentGateway.VNPAY)).thenReturn(paymentStrategy);
        when(paymentStrategy.processPayment(any(PaymentGatewayCommand.class))).thenReturn(
                PaymentGatewayResponse.builder()
                        .gatewayTransactionId("ORD-VNPAY01-123456")
                        .paymentUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?vnp_Amount=250000000")
                        .build()
        );

        PaymentInitResponse response = paymentService.initiatePayment(
                "user-1",
                new PaymentInitRequest("ORD-VNPAY01", PaymentGateway.VNPAY),
                "127.0.0.1"
        );

        assertThat(response.getPaymentGateway()).isEqualTo(PaymentGateway.VNPAY);
        assertThat(response.getPaymentUrl()).contains("sandbox.vnpayment.vn");

        ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(paymentCaptor.capture());
        Payment saved = paymentCaptor.getValue();
        assertThat(saved.getCurrency()).isEqualTo(Currency.VND);
        assertThat(saved.getAmount()).isEqualByComparingTo("2500000");
        assertThat(saved.getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    @DisplayName("initiatePayment for STRIPE keeps USD currency and amount")
    void initiatePayment_stripe_keepsUsd() {
        User user = User.builder().id("user-1").build();
        Order order = Order.builder()
                .id("ord-2")
                .orderCode("ORD-STRIPE01")
                .user(user)
                .totalAmount(new BigDecimal("49.50"))
                .currency(Currency.USD)
                .status(OrderStatus.PENDING)
                .build();

        when(orderRepository.findByOrderCodeIncludingItems("ORD-STRIPE01")).thenReturn(Optional.of(order));
        when(paymentStrategyFactory.getPaymentStrategy(PaymentGateway.STRIPE)).thenReturn(paymentStrategy);
        when(paymentStrategy.processPayment(any())).thenReturn(
                PaymentGatewayResponse.builder()
                        .gatewayTransactionId("cs_test_123")
                        .paymentUrl("https://checkout.stripe.com/c/pay/cs_test_123")
                        .build()
        );

        PaymentInitResponse response = paymentService.initiatePayment(
                "user-1",
                new PaymentInitRequest("ORD-STRIPE01", PaymentGateway.STRIPE),
                "127.0.0.1"
        );

        assertThat(response.getGatewayTransactionId()).isEqualTo("cs_test_123");
        ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(paymentCaptor.capture());
        assertThat(paymentCaptor.getValue().getCurrency()).isEqualTo(Currency.USD);
        assertThat(paymentCaptor.getValue().getAmount()).isEqualByComparingTo("49.50");
    }

    @Test
    @DisplayName("initiatePayment throws FORBIDDEN when another user tries to pay for the order")
    void initiatePayment_wrongOwner_throwsForbidden() {
        Order order = Order.builder()
                .orderCode("ORD-999")
                .user(User.builder().id("owner-id").build())
                .status(OrderStatus.PENDING)
                .build();
        when(orderRepository.findByOrderCodeIncludingItems("ORD-999")).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> paymentService.initiatePayment(
                "other-user",
                new PaymentInitRequest("ORD-999", PaymentGateway.VNPAY),
                "127.0.0.1"
        ))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    @DisplayName("initiatePayment throws PAYMENT_ALREADY_COMPLETED when order is not PENDING")
    void initiatePayment_alreadyConfirmed_throwsError() {
        Order order = Order.builder()
                .orderCode("ORD-888")
                .user(User.builder().id("user-1").build())
                .status(OrderStatus.CONFIRMED)
                .build();
        when(orderRepository.findByOrderCodeIncludingItems("ORD-888")).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> paymentService.initiatePayment(
                "user-1",
                new PaymentInitRequest("ORD-888", PaymentGateway.STRIPE),
                "127.0.0.1"
        ))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PAYMENT_ALREADY_COMPLETED);
    }
}
