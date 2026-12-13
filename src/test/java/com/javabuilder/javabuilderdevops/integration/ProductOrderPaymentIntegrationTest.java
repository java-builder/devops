package com.javabuilder.javabuilderdevops.integration;

import com.javabuilder.javabuilderdevops.common.PaymentGateway;
import com.javabuilder.javabuilderdevops.dto.request.*;
import com.javabuilder.javabuilderdevops.repository.RedisTokenRepository;
import com.javabuilder.javabuilderdevops.service.MailService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductOrderPaymentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RedisTokenRepository redisTokenRepository;

    @MockitoBean
    private MailService mailService;

    private String loginAndGetAccessToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthenticationRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asString();
    }

    @Test
    @DisplayName("GET /api/v1/products is public and returns seeded paginated products")
    void getProducts_publicEndpoint_returnsSeededData() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data").isArray())
                .andExpect(jsonPath("$.data.totalElements").isNumber());
    }

    @Test
    @DisplayName("End-to-end: ADMIN creates product -> USER orders (stock deducted) -> USER initiates VNPay -> USER cancels (stock restored)")
    void productOrderPaymentAndCancelFlow_endToEnd() throws Exception {
        String adminToken = loginAndGetAccessToken("admin@test.com", "123456");
        String userToken = loginAndGetAccessToken("user1@lazamart.com", "123456");

        // 1. ADMIN creates a new product with stock = 10
        CreateProductRequest createProductReq = new CreateProductRequest(
                "IT-SKU-9001",
                "Integration Test Keyboard",
                "RGB Wireless",
                "https://images.unsplash.com/photo-1587829741301-dc798b83add3",
                new BigDecimal("100.00"),
                10,
                null
        );

        MvcResult productRes = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createProductReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(201))
                .andReturn();

        String productId = objectMapper.readTree(productRes.getResponse().getContentAsString())
                .path("data").path("id").asString();

        // 2. Public GET /api/v1/products/{id} returns the product detail
        mockMvc.perform(get("/api/v1/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sku").value("IT-SKU-9001"))
                .andExpect(jsonPath("$.data.stockQuantity").value(10));

        // 3. USER places an order for quantity = 3
        CreateOrderRequest orderReq = new CreateOrderRequest(
                List.of(new OrderItemRequest(productId, 3)),
                "Integration test order"
        );

        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.totalAmount").value(300.00))
                .andReturn();

        JsonNode orderData = objectMapper.readTree(orderRes.getResponse().getContentAsString()).path("data");
        String orderId = orderData.path("id").asString();
        String orderCode = orderData.path("orderCode").asString();

        // 4. Verify stock was deducted to 7
        mockMvc.perform(get("/api/v1/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockQuantity").value(7));

        // 5. USER initiates VNPay payment for the order
        PaymentInitRequest paymentReq = new PaymentInitRequest(orderCode, PaymentGateway.VNPAY);
        MvcResult payRes = mockMvc.perform(post("/api/v1/payments/initiate")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentGateway").value("VNPAY"))
                .andReturn();

        String paymentUrl = objectMapper.readTree(payRes.getResponse().getContentAsString())
                .path("data").path("paymentUrl").asString();
        assertThat(paymentUrl)
                .startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?")
                .contains("vnp_CurrCode=VND");

        // 6. USER cannot confirm own order (403 Forbidden)
        mockMvc.perform(patch("/api/v1/orders/{id}/confirm", orderId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // 7. USER cancels own order -> stock restored back to 10
        mockMvc.perform(patch("/api/v1/orders/{id}/cancel", orderId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockQuantity").value(10));
    }
}
