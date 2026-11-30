package com.ecoloop.agent;

import com.ecoloop.entity.*;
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
 * Autonomous Procurement Agent tests: the compatibility gates, idempotency
 * (duplicate prevention), min-score policy and execution logging.
 */
@SpringBootTest
@ActiveProfiles("test")
class AutonomousProcurementAgentTest {

    @Autowired private AutonomousProcurementAgent agent;
    @Autowired private UserRepository users;
    @Autowired private ListingRepository listings;
    @Autowired private ProcurementRequestRepository requests;
    @Autowired private MatchRepository matches;
    @Autowired private NotificationRepository notifications;
    @Autowired private CategoryRepository categories;
    @Autowired private AgentExecutionLogRepository agentLogs;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbc;

    private User seller;
    private User buyer;

    @BeforeEach
    void setUp() {
        TestDataFactory.cleanDatabase(jdbc);
        seller = TestDataFactory.createUser(users, "seller@test.in", passwordEncoder.encode("pw12345678"), Role.SELLER);
        buyer = TestDataFactory.createUser(users, "buyer@test.in", passwordEncoder.encode("pw12345678"), Role.BUYER);
    }

    @Test
    void createsMatchForCompatibleRequestAndListing() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("8000"), Unit.KG, new BigDecimal("8"), "Grade A");
        ProcurementRequest request = TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        AgentRunResult result = agent.runForListing(listing.getId(), "EVENT_LISTING");

        assertEquals(1, result.matchesCreated());
        assertEquals(1, matches.count());
        Match match = matches.findAll().get(0);
        assertNotNull(match.getMatchScore());
        assertTrue(match.getMatchScore().doubleValue() >= 40, "score must pass min gate");
        assertNotNull(match.getScoreBreakdown(), "breakdown must be persisted");
        assertTrue(match.getScoreBreakdown().containsKey("materialMatch"));
    }

    @Test
    void duplicateRunsCreateOnlyOneMatch() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("8000"), Unit.KG, new BigDecimal("8"), "Grade A");
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        agent.runForListing(listing.getId(), "EVENT_LISTING");
        AgentRunResult second = agent.runForListing(listing.getId(), "EVENT_LISTING");
        agent.runPeriodicSweep();

        assertEquals(0, second.matchesCreated(), "second identical run must not duplicate");
        assertEquals(1, matches.count(), "exactly one match after repeated runs");
    }

    @Test
    void duplicateRunsCreateOnlyOneNotification() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("8000"), Unit.KG, new BigDecimal("8"), "Grade A");
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        agent.runForListing(listing.getId(), "EVENT_LISTING");
        agent.runPeriodicSweep();

        assertEquals(1, notifications.countByRecipientIdAndReadFalse(buyer.getId()),
                "buyer receives exactly one NEW_MATCH notification");
        assertEquals(1, notifications.countByRecipientIdAndReadFalse(seller.getId()),
                "seller receives exactly one SELLER_MATCH notification");
    }

    @Test
    void rejectsListingOverBudget() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("8000"), Unit.KG, new BigDecimal("25"), "Grade A");
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        AgentRunResult result = agent.runForListing(listing.getId(), "EVENT_LISTING");

        assertEquals(0, result.matchesCreated());
        assertEquals(0, matches.count());
    }

    @Test
    void rejectsListingTooFarAway() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("8000"), Unit.KG, new BigDecimal("8"), "Grade A");
        listing.setLatitude(new BigDecimal("12.971599")); // Bengaluru
        listing.setLongitude(new BigDecimal("77.594566"));
        listings.save(listing);
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("50"), "Grade A"); // 50 km from Hyderabad

        AgentRunResult result = agent.runForListing(listing.getId(), "EVENT_LISTING");

        assertEquals(0, result.matchesCreated());
        assertEquals(0, matches.count());
    }

    @Test
    void rejectsUnrelatedMaterial() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Plastic Scrap", new BigDecimal("8000"), Unit.KG, new BigDecimal("10"), "Grade A");
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        AgentRunResult result = agent.runForListing(listing.getId(), "EVENT_LISTING");

        assertEquals(0, result.matchesCreated());
    }

    @Test
    void rejectsInsufficientQuantity() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("1000"), Unit.KG, new BigDecimal("8"), "Grade A");
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        AgentRunResult result = agent.runForListing(listing.getId(), "EVENT_LISTING");

        assertEquals(0, result.matchesCreated());
    }

    @Test
    void rejectsConflictingQualityGrade() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("8000"), Unit.KG, new BigDecimal("8"), "Grade C");
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        AgentRunResult result = agent.runForListing(listing.getId(), "EVENT_LISTING");

        assertEquals(0, result.matchesCreated());
    }

    @Test
    void handlesUnitConversionTonnesVsKg() {
        // seller offers 10 tonnes @ ₹6/kg; buyer wants 5000 kg @ ₹10/kg → compatible
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("10"), Unit.TONNE, new BigDecimal("6"), "Grade A");
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        AgentRunResult result = agent.runForListing(listing.getId(), "EVENT_LISTING");

        assertEquals(1, result.matchesCreated());
    }

    @Test
    void logsEveryExecution() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("8000"), Unit.KG, new BigDecimal("8"), "Grade A");
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        agent.runForListing(listing.getId(), "EVENT_LISTING");

        assertEquals(1, agentLogs.count());
        AgentExecutionLog logEntry = agentLogs.findAll().get(0);
        assertEquals("EVENT_LISTING", logEntry.getTriggerType());
        assertEquals("SUCCESS", logEntry.getStatus());
        assertEquals(1, logEntry.getMatchesCreated());
        assertNotNull(logEntry.getStartedAt());
    }

    @Test
    void inactiveListingIsSkipped() {
        Listing listing = TestDataFactory.createListing(listings, categories, seller,
                "Wood Sawdust", new BigDecimal("8000"), Unit.KG, new BigDecimal("8"), "Grade A");
        listing.setStatus(ListingStatus.INACTIVE);
        listings.save(listing);
        TestDataFactory.createRequest(requests, buyer,
                "Wood Sawdust", new BigDecimal("5000"), Unit.KG, new BigDecimal("10"),
                new BigDecimal("100"), "Grade A");

        AgentRunResult result = agent.runForListing(listing.getId(), "EVENT_LISTING");

        assertEquals("SKIPPED", result.status());
        assertEquals(0, matches.count());
    }
}
