package com.javabuilder.javabuilderdevops.strategy.payment;

import com.javabuilder.javabuilderdevops.common.PaymentGateway;
import com.javabuilder.javabuilderdevops.exception.AppException;
import com.javabuilder.javabuilderdevops.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class PaymentStrategyFactory {

    private final Map<PaymentGateway, PaymentStrategy> strategies = new EnumMap<>(PaymentGateway.class);

    public PaymentStrategyFactory(List<PaymentStrategy> paymentStrategies) {
        for (PaymentStrategy strategy : paymentStrategies) {
            strategies.put(strategy.getPaymentGateway(), strategy);
        }
    }

    public PaymentStrategy getPaymentStrategy(PaymentGateway gateway) {
        PaymentStrategy strategy = strategies.get(gateway);
        if (strategy == null) {
            throw new AppException(ErrorCode.PAYMENT_GATEWAY_NOT_SUPPORTED);
        }
        return strategy;
    }
}
