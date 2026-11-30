package com.ecoloop.service;

import com.ecoloop.dto.CarbonImpactResponse;
import com.ecoloop.entity.*;
import com.ecoloop.exception.ConflictException;
import com.ecoloop.repository.*;
import com.ecoloop.support.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Carbon Impact Calculator tests — deterministic arithmetic with the
 * configured, documented factors (spec §7.5 example: 500 kg wood sawdust
 * → 215 kg CO2, 10 trees; our 5000 kg → 2150 kg CO2, 100 trees).
 */
@SpringBootTest
@ActiveProfiles("test")
class CarbonImpactServiceTest {

    @Autowired private CarbonImpactService carbonImpactService;
    @Autowired private UserRepository users;
    @Autowired private ListingRepository listings;
    @Autowired private CategoryRepository categories;
    @Autowired private MaterialRepository materials;
    @Autowired private TransactionRepository transactions;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbc;

    private User seller;
    private User buyer;

    @BeforeEach
    void setUp() {
        TestDataFactory.cleanDatabase(jdbc);
        seller = TestDataFactory.createUser(users, "seller2@test.in", passwordEncoder.encode("pw12345678"), Role.SELLER);
        buyer = TestDataFactory.createUser(users, "buyer2@test.in", passwordEncoder.encode("pw12345678"), Role.BUYER);
    }

    private Transaction completedTransaction(String materialName, BigDecimal qtyKg) {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                materialName, qtyKg, Unit.KG, new BigDecimal("8"), "Grade A");
        Transaction t = new Transaction();
        t.setListing(listing);
        t.setBuyer(buyer);
        t.setSeller(seller);
        t.setQuantity(qtyKg);
        t.setUnit(Unit.KG);
        t.setPricePerUnit(new BigDecimal("8"));
        t.setTotalAmount(qtyKg.multiply(new BigDecimal("8")));
        t.setStatus(TransactionStatus.COMPLETED);
        return transactions.save(t);
    }

    @Test
    void calculatesSpecExampleForWoodSawdust() {
        // 5000 kg → 2150 kg CO2 (0.43/kg), 5000 kg landfill, 100 trees (20/tonne)
        Transaction t = completedTransaction("Wood Sawdust", new BigDecimal("5000"));
        CarbonImpactResponse impact = carbonImpactService.calculateForTransaction(t.getId());

        assertEquals(new BigDecimal("2150.000"), impact.co2SavedKg());
        assertEquals(new BigDecimal("5000.000"), impact.landfillReducedKg());
        assertEquals(new BigDecimal("100.000"), impact.treesEquivalent());
        assertEquals("1.0", impact.methodVersion());
    }

    @Test
    void materialSpecificFactorBeatsCategoryDefault() {
        // Aluminium has a material-specific factor (10.0 vs category default)
        Transaction t = completedTransaction("Aluminium Scrap", new BigDecimal("100"));
        materials.findByNameIgnoreCase("Aluminium Scrap").ifPresent(m -> {
            t.getListing().setMaterial(m);
            listings.save(t.getListing());
        });
        CarbonImpactResponse impact = carbonImpactService.calculateForTransaction(t.getId());

        assertEquals(new BigDecimal("1000.000"), impact.co2SavedKg());
    }

    @Test
    void isIdempotentAndRejectsSecondCalculation() {
        Transaction t = completedTransaction("Wood Sawdust", new BigDecimal("5000"));
        carbonImpactService.calculateForTransaction(t.getId());
        assertThrows(ConflictException.class,
                () -> carbonImpactService.calculateForTransaction(t.getId()));
    }

    @Test
    void impactIsRetrievableByTransaction() {
        Transaction t = completedTransaction("Rice Husk", new BigDecimal("2000"));
        carbonImpactService.calculateForTransaction(t.getId());
        CarbonImpactResponse impact = carbonImpactService.getForTransaction(t.getId());
        assertEquals(new BigDecimal("860.000"), impact.co2SavedKg()); // 2000 × 0.43
    }
}
