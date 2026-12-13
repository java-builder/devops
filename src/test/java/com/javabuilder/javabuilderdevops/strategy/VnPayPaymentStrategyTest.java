package com.javabuilder.javabuilderdevops.strategy;

import com.javabuilder.javabuilderdevops.common.Currency;
import com.javabuilder.javabuilderdevops.common.PaymentGateway;
import com.javabuilder.javabuilderdevops.dto.response.PaymentGatewayResponse;
import com.javabuilder.javabuilderdevops.strategy.payment.PaymentGatewayCommand;
import com.javabuilder.javabuilderdevops.strategy.payment.vnpay.VnPayPaymentStrategy;
import com.javabuilder.javabuilderdevops.strategy.payment.vnpay.VnPayProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class VnPayPaymentStrategyTest {

    private VnPayPaymentStrategy strategy;

    @BeforeEach
    void setUp() {
        VnPayProperties props = new VnPayProperties();
        props.setTmnCode("TESTTMN1");
        props.setSecretKey("TESTSECRETKEY1234567890ABCDEFGH");
        props.setVnpUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        props.setReturnUrl("http://localhost:4200/payment/result?gateway=VNPAY");
        strategy = new VnPayPaymentStrategy(props);
    }

    @Test
    @DisplayName("getPaymentGateway returns VNPAY")
    void getPaymentGateway_returnsVnPay() {
        assertThat(strategy.getPaymentGateway()).isEqualTo(PaymentGateway.VNPAY);
    }

    @Test
    @DisplayName("processPayment builds signed VNPay URL with VND currency, amount*100, and Asia/Ho_Chi_Minh date")
    void processPayment_generatesValidSignedUrl() {
        PaymentGatewayCommand command = PaymentGatewayCommand.builder()
                .orderCode("ORD-TEST001")
                .totalPrice(new BigDecimal("250000"))
                .currency(Currency.VND)
                .clientIp("127.0.0.1")
                .lineItems(List.of())
                .build();

        PaymentGatewayResponse response = strategy.processPayment(command);

        String todayPrefix = ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))
                .format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        assertThat(response.getGatewayTransactionId()).isEqualTo("ORD-TEST001");
        assertThat(response.getPaymentUrl())
                .startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?")
                .contains("vnp_TmnCode=TESTTMN1")
                .contains("vnp_CurrCode=VND")
                .contains("vnp_Amount=25000000")
                .contains("vnp_CreateDate=" + todayPrefix)
                .contains("vnp_SecureHash=");
    }
}
