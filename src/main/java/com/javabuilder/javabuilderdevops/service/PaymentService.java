package com.javabuilder.javabuilderdevops.service;

import com.javabuilder.javabuilderdevops.dto.request.PaymentInitRequest;
import com.javabuilder.javabuilderdevops.dto.response.PaymentInitResponse;

public interface PaymentService {

    PaymentInitResponse initiatePayment(String userId, PaymentInitRequest request, String clientIp);
}
