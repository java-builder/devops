package com.javabuilder.javabuilderdevops.service.impl;

import com.javabuilder.javabuilderdevops.common.Currency;
import com.javabuilder.javabuilderdevops.common.OrderStatus;
import com.javabuilder.javabuilderdevops.common.PaymentGateway;
import com.javabuilder.javabuilderdevops.common.PaymentStatus;
import com.javabuilder.javabuilderdevops.dto.request.PaymentInitRequest;
import com.javabuilder.javabuilderdevops.dto.response.PaymentGatewayResponse;
import com.javabuilder.javabuilderdevops.dto.response.PaymentInitResponse;
import com.javabuilder.javabuilderdevops.entity.Order;
import com.javabuilder.javabuilderdevops.entity.Payment;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import com.javabuilder.javabuilderdevops.repository.OrderRepository;
import com.javabuilder.javabuilderdevops.repository.PaymentRepository;
import com.javabuilder.javabuilderdevops.service.PaymentService;
import com.javabuilder.javabuilderdevops.strategy.payment.PaymentGatewayCommand;
import com.javabuilder.javabuilderdevops.strategy.payment.PaymentStrategy;
import com.javabuilder.javabuilderdevops.strategy.payment.PaymentStrategyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "PAYMENT-SERVICE")
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PaymentStrategyFactory paymentStrategyFactory;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public PaymentInitResponse initiatePayment(String userId, PaymentInitRequest request, String clientIp) {
        Order order = orderRepository.findByOrderCodeIncludingItems(request.orderCode())
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_EXISTED));

        if (!order.getUser().getId().equals(userId)) {
            log.warn("Initiate payment denied: userId={} is not owner of orderCode={}", userId, order.getOrderCode());
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            log.warn("Initiate payment rejected: orderCode={} has status={}", order.getOrderCode(), order.getStatus());
            throw new AppException(ErrorCode.PAYMENT_ALREADY_COMPLETED);
        }

        Currency orderCurrency = order.getCurrency() != null ? order.getCurrency() : Currency.USD;
        Currency paymentCurrency = request.paymentGateway() == PaymentGateway.VNPAY
                ? Currency.VND
                : orderCurrency;
        BigDecimal paymentAmount = (paymentCurrency == Currency.VND && orderCurrency == Currency.USD)
                ? order.getTotalAmount().multiply(BigDecimal.valueOf(25000)).setScale(0, RoundingMode.HALF_UP)
                : order.getTotalAmount();

        PaymentGatewayCommand command = PaymentGatewayCommand.builder()
                .orderCode(order.getOrderCode())
                .totalPrice(paymentAmount)
                .currency(paymentCurrency)
                .clientIp(clientIp)
                .lineItems(order.getOrderItems().stream()
                        .map(item -> PaymentGatewayCommand.LineItem.builder()
                                .name(item.getProduct().getName())
                                .quantity(item.getQuantity())
                                .unitPrice(item.getUnitPrice())
                                .build())
                        .toList())
                .build();

        PaymentStrategy paymentStrategy = paymentStrategyFactory.getPaymentStrategy(request.paymentGateway());
        PaymentGatewayResponse gatewayResponse = paymentStrategy.processPayment(command);

        Payment payment = Payment.builder()
                .order(order)
                .paymentGateway(request.paymentGateway())
                .amount(paymentAmount)
                .currency(paymentCurrency)
                .gatewayTransactionId(gatewayResponse.getGatewayTransactionId())
                .paymentStatus(PaymentStatus.PENDING)
                .build();
        paymentRepository.save(payment);

        log.info("Payment initiated: id={}, gateway={}, orderCode={}, txnId={}",
                payment.getId(), request.paymentGateway(), order.getOrderCode(), gatewayResponse.getGatewayTransactionId());

        return PaymentInitResponse.builder()
                .paymentUrl(gatewayResponse.getPaymentUrl())
                .gatewayTransactionId(gatewayResponse.getGatewayTransactionId())
                .paymentGateway(request.paymentGateway())
                .build();
    }
}
