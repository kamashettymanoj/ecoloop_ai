package com.ecoloop;

import com.ecoloop.repository.UserRepository;
import com.ecoloop.support.TestDataFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Security matrix: role-based authorization, ownership checks,
 * invalid/expired tokens, admin-only endpoints.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder passwordEncoder;

    private String sellerToken;
    private String otherSellerToken;
    private String buyerToken;

    @BeforeEach
    void setUp() throws Exception {
        TestDataFactory.cleanDatabase(jdbc);
        sellerToken = login("seller.sec@test.in", "pw12345678", "SELLER");
        otherSellerToken = login("seller2.sec@test.in", "pw12345678", "SELLER");
        buyerToken = login("buyer.sec@test.in", "pw12345678", "BUYER");
    }

    private String login(String email, String password, String role) throws Exception {
        TestDataFactory.createUser(users, email, passwordEncoder.encode(password),
                com.ecoloop.entity.Role.valueOf(role));
        var result = mvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void roleRestrictionsAreEnforced() throws Exception {
        // buyers cannot create listings (403 via @PreAuthorize)
        mvc.perform(multipart("/api/listings")
                        .file(new org.springframework.mock.web.MockMultipartFile("listing", "",
                                "application/json",
                                "{\"materialName\":\"Wood Sawdust\",\"quantity\":100,\"unit\":\"KG\",\"pricePerUnit\":5}"
                                        .getBytes()))
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());
        // sellers cannot create procurement requests (403 via @PreAuthorize)
        mvc.perform(post("/api/procurement-requests")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType("application/json")
                        .content("{\"materialName\":\"x\",\"quantity\":1,\"unit\":\"KG\",\"maxPricePerUnit\":1}"))
                .andExpect(status().isForbidden());
        // admin endpoints require admin
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/analytics").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidAndExpiredTokensAreRejected() throws Exception {
        mvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer not.a.valid.token"))
                .andExpect(status().isUnauthorized());
        // expired token: signed with correct secret but past expiry — craft manually
        String expired = com.ecoloop.security.JwtServiceTestHelper.expiredTokenFor("buyer.sec@test.in");
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ownershipIsEnforcedOnListings() throws Exception {
        // seller A creates a listing
        var created = mvc.perform(multipart("/api/listings")
                        .file(new org.springframework.mock.web.MockMultipartFile("listing", "",
                                "application/json",
                                "{\"materialName\":\"Wood Sawdust\",\"quantity\":100,\"unit\":\"KG\",\"pricePerUnit\":5}"
                                        .getBytes()))
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isCreated())
                .andReturn();
        long listingId = mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // seller B cannot delete or edit seller A's listing
        mvc.perform(delete("/api/listings/" + listingId)
                        .header("Authorization", "Bearer " + otherSellerToken))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(org.springframework.http.HttpMethod.PUT, "/api/listings/" + listingId)
                        .file(new org.springframework.mock.web.MockMultipartFile("listing", "",
                                "application/json",
                                "{\"materialName\":\"Plastic Scrap\",\"quantity\":100,\"unit\":\"KG\",\"pricePerUnit\":5}"
                                        .getBytes()))
                        .header("Authorization", "Bearer " + otherSellerToken))
                .andExpect(status().isForbidden());

        // owner can delete
        mvc.perform(delete("/api/listings/" + listingId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void selfRegistrationAsAdminIsBlocked() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content("{\"name\":\"Hacker\",\"email\":\"hacker@test.in\","
                                + "\"password\":\"Hacker@123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateEmailRegistrationConflicts() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content("{\"name\":\"Dup\",\"email\":\"seller.sec@test.in\","
                                + "\"password\":\"Seller@123\",\"role\":\"SELLER\"}"))
                .andExpect(status().isConflict());
    }
}
