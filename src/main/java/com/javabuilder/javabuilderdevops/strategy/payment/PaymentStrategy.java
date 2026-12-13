package com.javabuilder.javabuilderdevops.strategy.payment;

import com.javabuilder.javabuilderdevops.common.PaymentGateway;
import com.javabuilder.javabuilderdevops.dto.response.PaymentGatewayResponse;

public interface PaymentStrategy {

    PaymentGateway getPaymentGateway();

    PaymentGatewayResponse processPayment(PaymentGatewayCommand command);
}
