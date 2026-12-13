package com.javabuilder.javabuilderdevops.integration;

import com.javabuilder.javabuilderdevops.dto.request.AssignRolesRequest;
import com.javabuilder.javabuilderdevops.dto.request.AuthenticationRequest;
import com.javabuilder.javabuilderdevops.dto.request.CreateUserRequest;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndRbacIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RedisTokenRepository redisTokenRepository;

    @MockitoBean
    private MailService mailService;

    private String loginAndGetAccessToken(String email, String password) throws Exception {
        AuthenticationRequest req = new AuthenticationRequest(email, password);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asString();
    }

    @Test
    @DisplayName("Full register -> login -> my-info flow works end-to-end with JWT")
    void registerLoginAndMyInfo_success() throws Exception {
        String email = "it-user@lazamart.com";
        CreateUserRequest registerReq = new CreateUserRequest(email, "123456", "IT User");

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.email").value(email));

        String token = loginAndGetAccessToken(email, "123456");

        mockMvc.perform(get("/api/v1/users/my-info")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.roles[0]").value("USER"));
    }

    @Test
    @DisplayName("Protected endpoint returns 401 when no JWT is provided")
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/my-info"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("RBAC blocks USER from admin endpoints (403) and allows ADMIN (200)")
    void rbacEnforcement_userBlockedAdminAllowed() throws Exception {
        String userToken = loginAndGetAccessToken("user1@lazamart.com", "123456");
        String adminToken = loginAndGetAccessToken("admin@test.com", "123456");

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data").isArray());

        mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @DisplayName("ADMIN can assign STAFF role to a user via PUT /api/v1/users/{id}/roles")
    void adminCanAssignRoleToUser() throws Exception {
        String userToken = loginAndGetAccessToken("user2@lazamart.com", "123456");
        MvcResult infoRes = mockMvc.perform(get("/api/v1/users/my-info")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn();
        String userId = objectMapper.readTree(infoRes.getResponse().getContentAsString())
                .path("data").path("id").asString();
        assertThat(userId).isNotBlank();

        String adminToken = loginAndGetAccessToken("admin@test.com", "123456");
        AssignRolesRequest assignReq = new AssignRolesRequest(List.of("STAFF"));

        mockMvc.perform(put("/api/v1/users/{id}/roles", userId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0]").value("STAFF"));
    }
}
