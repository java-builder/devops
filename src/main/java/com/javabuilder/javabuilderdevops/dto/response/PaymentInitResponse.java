package com.javabuilder.javabuilderdevops.dto.response;

import com.javabuilder.javabuilderdevops.common.PaymentGateway;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentInitResponse {
    private String paymentUrl;
    private String gatewayTransactionId;
    private PaymentGateway paymentGateway;
}
