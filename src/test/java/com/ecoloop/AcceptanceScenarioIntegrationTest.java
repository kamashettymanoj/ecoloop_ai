package com.ecoloop;

import com.ecoloop.agent.AutonomousProcurementAgent;
import com.ecoloop.repository.*;
import com.ecoloop.support.TestDataFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * THE FINAL END-TO-END ACCEPTANCE TEST (spec §33, roadmap §32):
 * register seller → register buyer → listing + classification → marketplace →
 * procurement request → autonomous match → notification → recommendation →
 * inquiry → reply → transaction → carbon impact → dashboard → admin protection.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcceptanceScenarioIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private AutonomousProcurementAgent agent;
    @Autowired private MatchRepository matches;
    @Autowired private NotificationRepository notifications;

    private String sellerToken;
    private String buyerToken;

    @BeforeEach
    void setUp() throws Exception {
        TestDataFactory.cleanDatabase(jdbc);
    }

    @Test
    void fullAcceptanceScenario() throws Exception {
        // 1. Register seller
        sellerToken = register("Green Boards", "seller.accept@test.in", "Seller@123", "SELLER");
        // 2. Register buyer
        buyerToken = register("Eco Furniture", "buyer.accept@test.in", "Buyer@123", "BUYER");

        // 3. Seller creates listing — classification agent standardizes it
        String listingJson = "{\"materialName\":\"Wood Sawdust\",\"description\":\"Fine brown powder from furniture cutting.\","
                + "\"quantity\":8000,\"unit\":\"KG\",\"quality\":\"Grade A\",\"pricePerUnit\":8,"
                + "\"location\":\"Hyderabad\",\"latitude\":17.385044,\"longitude\":78.486671}";
        MvcResult listingResult = mvc.perform(multipart("/api/listings")
                        .file(new MockMultipartFile("images", "img.jpg", "image/jpeg",
                                new byte[]{1, 2, 3}))
                        .file(new MockMultipartFile("listing", "", "application/json",
                                listingJson.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.classifiedMaterial").value("Wood Sawdust"))
                .andExpect(jsonPath("$.classifiedCategory").value("Biomass"))
                .andReturn();
        long listingId = mapper.readTree(listingResult.getResponse().getContentAsString()).get("id").asLong();

        // 4. Listing appears in marketplace (public browse)
        mvc.perform(get("/api/listings?page=0&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(listingId));

        // 5. Buyer creates procurement request (5000 kg, ₹10/kg, 100 km, monthly, Grade A)
        mvc.perform(post("/api/procurement-requests")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType("application/json")
                        .content("{\"materialName\":\"Wood Sawdust\",\"quantity\":5000,\"unit\":\"KG\","
                                + "\"maxPricePerUnit\":10,\"maxDistanceKm\":100,\"frequency\":\"MONTHLY\","
                                + "\"quality\":\"Grade A\",\"location\":\"Hyderabad\","
                                + "\"latitude\":17.385044,\"longitude\":78.486671}"))
                .andExpect(status().isCreated());

        // 6. Autonomous Procurement Agent detects the compatible listing
        var result = agent.runPeriodicSweep();
        assertEquals(1, result.matchesCreated(), "agent must create exactly one match");

        // 7. Match persisted with explainable score
        assertEquals(1, matches.count());
        mvc.perform(get("/api/matches").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matchScore").isNumber())
                .andExpect(jsonPath("$[0].scoreBreakdown.materialMatch").isNumber())
                .andExpect(jsonPath("$[0].scoreBreakdown.weights.material").value(0.30));

        // 8. Buyer receives NEW_MATCH notification
        mvc.perform(get("/api/notifications").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("NEW_MATCH"));
        assertTrue(notifications.countByRecipientIdAndReadFalse(
                        getUserId(buyerToken)) > 0);

        // 9. Buyer views recommendation & contacts seller
        mvc.perform(post("/api/matches/{id}/view", 1L).header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VIEWED"));

        MvcResult inquiry = mvc.perform(post("/api/inquiries/listing/" + listingId)
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType("application/json")
                        .content("{\"message\":\"Is Grade A sawdust available monthly?\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long inquiryId = mapper.readTree(inquiry.getResponse().getContentAsString()).get("id").asLong();

        // 10. Seller replies
        mvc.perform(post("/api/inquiries/" + inquiryId + "/reply")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType("application/json")
                        .content("{\"reply\":\"Yes — ₹8/kg FOB Hyderabad.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPLIED"));

        // 11. Transaction created and completed
        MvcResult tx = mvc.perform(post("/api/transactions")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType("application/json")
                        .content("{\"listingId\":" + listingId + ",\"quantity\":5000,\"pricePerUnit\":8}"))
                .andExpect(status().isCreated())
                .andReturn();
        long txId = mapper.readTree(tx.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/transactions/{id}/complete", txId)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 12. Carbon Impact Calculator (spec example: 5000 kg → 2150 kg CO2, 100 trees)
        mvc.perform(get("/api/carbon-impact/" + txId).header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.co2SavedKg").value(2150.000))
                .andExpect(jsonPath("$.landfillReducedKg").value(5000.000))
                .andExpect(jsonPath("$.treesEquivalent").value(100.000));

        // 13. Buyer dashboard shows live data
        mvc.perform(get("/api/dashboard/me").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("BUYER"))
                .andExpect(jsonPath("$.stats.transactions").value(1))
                .andExpect(jsonPath("$.stats.co2SavedKg").value(2150.0));

        // 14. Admin endpoints protected from non-admins
        mvc.perform(get("/api/admin/analytics").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestsGet401AndValidationErrorsGet400() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    private String register(String name, String email, String password, String role) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content("{\"name\":\"" + name + "\",\"email\":\"" + email
                                + "\",\"password\":\"" + password + "\",\"role\":\"" + role + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = mapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private long getUserId(String token) throws Exception {
        MvcResult result = mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
