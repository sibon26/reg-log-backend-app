package com.auth.backend;

import com.auth.backend.entity.Toy;
import com.auth.backend.repository.ToyRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlayWonderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ToyRepository toyRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "user@playwonder.com", roles = "USER")
    void adminEndpointsAreBlockedForCustomers() throws Exception {
        mockMvc.perform(get("/api/admin/products"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@playwonder.com", roles = "ADMIN")
    void adminEndpointsAllowAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/products?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(850));
    }

    @Test
    @WithMockUser(username = "user@playwonder.com", roles = "USER")
    void customerOrderWithGiftWrapAndCancelRestoresStock() throws Exception {
        Toy toy = toyRepository.findById(2L).orElseThrow();
        int stockBefore = toy.getStockQuantity();

        String payload = """
                {
                  "shippingAddress": "221B Play Street",
                  "shippingCity": "Bengaluru",
                  "shippingPincode": "560038",
                  "shippingPhone": "8888888888",
                  "paymentMethod": "CARD",
                  "giftWrap": true,
                  "giftMessage": "Happy Birthday!",
                  "items": [{ "toyId": 2, "quantity": 2 }]
                }
                """;

        MvcResult createRes = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.giftWrap").value(true))
                .andExpect(jsonPath("$.data.giftMessage").value("Happy Birthday!"))
                .andReturn();

        JsonNode root = objectMapper.readTree(createRes.getResponse().getContentAsString());
        long orderId = root.path("data").path("id").asLong();

        assertEquals(stockBefore - 2, toyRepository.findById(2L).orElseThrow().getStockQuantity());

        mockMvc.perform(put("/api/orders/" + orderId + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        assertEquals(stockBefore, toyRepository.findById(2L).orElseThrow().getStockQuantity());
    }

    @Test
    @WithMockUser(username = "user@playwonder.com", roles = "USER")
    void wishlistStockAlertAndVerifiedReviewWorkEndToEnd() throws Exception {
        mockMvc.perform(post("/api/wishlist/5/toggle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.wishlisted").value(true));

        mockMvc.perform(post("/api/stock-alerts/5/toggle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subscribed").value(true));

        String reviewJson = """
                {
                  "rating": 4,
                  "title": "Should not pass",
                  "comment": "Never purchased this toy"
                }
                """;
        mockMvc.perform(post("/api/products/800/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "user@playwonder.com", roles = "USER")
    void customerProfileCanBeUpdated() throws Exception {
        String updateJson = """
                {
                  "fullName": "Demo Customer Updated",
                  "mobileNumber": "8888888888",
                  "defaultAddress": "42 Toyland Avenue",
                  "defaultCity": "Pune",
                  "defaultPincode": "411001"
                }
                """;

        mockMvc.perform(put("/api/auth/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Demo Customer Updated"))
                .andExpect(jsonPath("$.data.defaultCity").value("Pune"));
    }

    @Test
    @WithMockUser(username = "user@playwonder.com", roles = "USER")
    void ragChatbotRetrievesMatchingToysAndPolicies() throws Exception {
        mockMvc.perform(get("/api/chat/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.catalogSize").value(850));

        String chatJson = """
                {
                  "message": "Suggest STEM toys for 6-8 years under 3000 with promo codes"
                }
                """;

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chatJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value("LOCAL_MYSQL_RAG"))
                .andExpect(jsonPath("$.data.suggestedToys").isArray())
                .andExpect(jsonPath("$.data.suggestedToys[0].name").isNotEmpty());
    }
}
