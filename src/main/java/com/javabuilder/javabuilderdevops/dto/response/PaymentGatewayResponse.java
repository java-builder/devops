package com.javabuilder.javabuilderdevops.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentGatewayResponse {
    private String gatewayTransactionId;
    private String paymentUrl;
}
