package com.foodfusion.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FoodFusionApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullEndToEndOrderAndAdminFlow() throws Exception {
        // 1. Public discovery: list restaurants, pureVeg filter, global search
        mockMvc.perform(get("/api/restaurants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)));

        mockMvc.perform(get("/api/restaurants").param("pureVeg", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].pureVeg", everyItem(is(true))));

        mockMvc.perform(get("/api/restaurants/search").param("q", "Biryani"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurants", not(empty())))
                .andExpect(jsonPath("$.dishes", not(empty())));

        // 2. Register new customer + duplicate email conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Foodie\",\"email\":\"testfoodie@foodfusion.com\",\"password\":\"secret123\",\"phone\":\"9876500000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.walletBalance", is(500.0)));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Duplicate\",\"email\":\"testfoodie@foodfusion.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isConflict());

        // 3. Login as seeded customer
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@foodfusion.com\",\"password\":\"user123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyString())))
                .andReturn();

        String customerToken = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("token").asText();

        // 4. Add item from Restaurant 1 to cart
        mockMvc.perform(post("/api/cart/mutate")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuItemId\":1,\"quantity\":2,\"replaceExistingRestaurant\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity", is(2)))
                .andExpect(jsonPath("$.subtotal", greaterThan(0.0)));

        // 5. Cross-restaurant cart conflict returns 409 when replaceExistingRestaurant=false
        mockMvc.perform(post("/api/cart/mutate")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuItemId\":8,\"quantity\":1,\"replaceExistingRestaurant\":false}"))
                .andExpect(status().isConflict());

        // 6. Validate coupon FUSION50
        mockMvc.perform(get("/api/coupons/validate")
                        .param("code", "FUSION50")
                        .param("subtotal", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid", is(true)))
                .andExpect(jsonPath("$.discountAmount", is(150.0)));

        // 7. Place order & advance status
        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deliveryAddressText\":\"12th Main, Indiranagar, Bengaluru\",\"paymentMethod\":\"UPI\",\"couponCode\":\"FUSION50\",\"tipAmount\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderNumber", startsWith("FF-")))
                .andExpect(jsonPath("$.status", is("PLACED")))
                .andExpect(jsonPath("$.discountAmount", is(150.0)))
                .andReturn();

        long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/orders/" + orderId + "/advance")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CONFIRMED")));

        // 8. Customer cannot access admin endpoint (403)
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // 9. Admin login & stats verification (200)
        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@foodfusion.com\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();

        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRestaurants", is(10)))
                .andExpect(jsonPath("$.totalOrders", greaterThanOrEqualTo(2)));

        // 10. Wallet top-up, FoodFusion Gold subscription, and Table Booking flow
        mockMvc.perform(post("/api/user/wallet/topup")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletBalance", greaterThan(1000.0)));

        mockMvc.perform(post("/api/user/gold/subscribe")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goldMember", is(true)));

        String tomorrow = java.time.LocalDate.now().plusDays(1).toString();
        MvcResult bookingRes = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restaurantId\":1,\"bookingDate\":\"" + tomorrow + "\",\"timeSlot\":\"08:30 PM\",\"guests\":4,\"seatingPreference\":\"Rooftop\",\"specialOccasion\":\"Birthday\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingCode", startsWith("TBL-")))
                .andExpect(jsonPath("$.status", is("CONFIRMED")))
                .andReturn();

        long bookingId = objectMapper.readTree(bookingRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/admin/bookings")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())));

        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));
    }
}
