package com.javabuilder.javabuilderdevops.strategy.payment.vnpay;

import com.javabuilder.javabuilderdevops.common.Currency;
import com.javabuilder.javabuilderdevops.common.PaymentGateway;
import com.javabuilder.javabuilderdevops.dto.response.PaymentGatewayResponse;
import com.javabuilder.javabuilderdevops.strategy.payment.PaymentGatewayCommand;
import com.javabuilder.javabuilderdevops.strategy.payment.PaymentStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j(topic = "VNPAY-PAYMENT-STRATEGY")
public class VnPayPaymentStrategy implements PaymentStrategy {

    private final VnPayProperties vnPayProperties;

    @Override
    public PaymentGateway getPaymentGateway() {
        return PaymentGateway.VNPAY;
    }

    @Override
    public PaymentGatewayResponse processPayment(PaymentGatewayCommand command) {
        BigDecimal totalPrice = command.totalPrice();
        if (command.currency() == Currency.USD) {
            totalPrice = totalPrice.multiply(BigDecimal.valueOf(25000));
        }
        long amount = totalPrice.multiply(BigDecimal.valueOf(100)).longValue();
        String vnpIpAddr = command.clientIp();
        String vnpTxnRef = VnPayUtils.getRandomNumber(8);

        Map<String, String> vnpParams = new HashMap<>();
        vnpParams.put("vnp_Version", vnPayProperties.getVersion());
        vnpParams.put("vnp_Command", vnPayProperties.getCommand());
        vnpParams.put("vnp_TmnCode", vnPayProperties.getTmnCode());
        vnpParams.put("vnp_OrderType", vnPayProperties.getVnpOrderType());
        vnpParams.put("vnp_ReturnUrl", vnPayProperties.getReturnUrl());
        vnpParams.put("vnp_IpAddr", vnpIpAddr);
        vnpParams.put("vnp_Amount", String.valueOf(amount));
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_Locale", "vn");
        vnpParams.put("vnp_TxnRef", vnpTxnRef);
        vnpParams.put("vnp_OrderInfo", "Payment for orderCode " + command.orderCode());

        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        String vnpCreateDate = formatter.format(calendar.getTime());

        vnpParams.put("vnp_CreateDate", vnpCreateDate);
        calendar.add(Calendar.MINUTE, 15);
        String vnpExpireDate = formatter.format(calendar.getTime());
        vnpParams.put("vnp_ExpireDate", vnpExpireDate);

        List<String> fieldNames = new ArrayList<>(vnpParams.keySet());
        Collections.sort(fieldNames);

        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        Iterator<String> itr = fieldNames.iterator();
        while (itr.hasNext()) {
            String fieldName = itr.next();
            String fieldValue = vnpParams.get(fieldName);
            if ((fieldValue != null) && (!fieldValue.isEmpty())) {
                hashData.append(fieldName);
                hashData.append('=');
                hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII));
                query.append('=');
                query.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                if (itr.hasNext()) {
                    query.append('&');
                    hashData.append('&');
                }
            }
        }
        String vnpSecureHash = VnPayUtils.hmacSHA512(vnPayProperties.getSecretKey(), hashData.toString());
        String queryUrl = query.append("&vnp_SecureHash=").append(vnpSecureHash).toString();
        String paymentUrl = vnPayProperties.getVnpUrl() + "?" + queryUrl;

        return PaymentGatewayResponse.builder()
                .gatewayTransactionId(command.orderCode())
                .paymentUrl(paymentUrl)
                .build();
    }
}
