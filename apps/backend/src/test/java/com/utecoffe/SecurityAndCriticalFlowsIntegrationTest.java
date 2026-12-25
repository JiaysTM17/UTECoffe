package com.utecoffe;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndCriticalFlowsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publicCatalogAndHealthEndpointsReturnOkWithCorrelationHeader() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());

        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/reviews/product/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("passwordHash"))));
    }

    @Test
    void privilegedKdsAndAlgorithmEndpointsBlockAnonymousAndCustomerUsers() throws Exception {
        mockMvc.perform(get("/api/kds/orders/1"))
                .andExpect(status().is4xxClientError());

        mockMvc.perform(get("/api/v1/algorithms/rfm-churn"))
                .andExpect(status().is4xxClientError());

        mockMvc.perform(get("/api/v1/algorithms/merkle-audit-proof"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerRoleForbiddenFromStaffKdsAndAdminRoutes() throws Exception {
        mockMvc.perform(get("/api/kds/orders/1"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/algorithms/rfm-churn"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminRoleAccessesProtectedMerkleAuditProofAndDynamicPricing() throws Exception {
        mockMvc.perform(get("/api/v1/algorithms/merkle-audit-proof"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/v1/algorithms/dynamic-pricing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void apiValidationMalformedInputsAndNotFoundReturnCleanErrorEnvelopes() throws Exception {
        // Invalid DTO registration payload -> HTTP 400 validation map
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"12\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Bad geo coordinates -> HTTP 400
        mockMvc.perform(get("/api/stores/nearest").param("lat", "999").param("lng", "106"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Malformed ISO date -> HTTP 400
        mockMvc.perform(get("/api/v1/algorithms/reservation-yield").param("desiredTime", "not-iso-time"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Missing order code -> HTTP 404
        mockMvc.perform(get("/api/orders/UTE-NONEXISTENT-999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void webMvcCartEndpointRequiresValidCsrfToken() throws Exception {
        mockMvc.perform(post("/cart/update")
                        .param("itemId", "1")
                        .param("quantity", "2"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/cart/update")
                        .with(csrf())
                        .param("itemId", "1")
                        .param("quantity", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void loginPageExposesQuickTrialOptionAndQuickLoginRequiresValidCsrf() throws Exception {
        mockMvc.perform(get("/auth/login"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("quickLoginEnabled", true));

        mockMvc.perform(post("/auth/quick-login")
                        .param("account", "bronze"))
                .andExpect(status().isForbidden());
    }
}
