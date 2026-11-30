package com.ecoloop.support;

import com.ecoloop.entity.*;
import com.ecoloop.repository.*;

import java.math.BigDecimal;

/** Builds test fixtures directly via repositories. */
public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static User createUser(UserRepository users, String email, String passwordHash, Role role) {
        User u = new User("Test " + role, email, passwordHash, role);
        u.setLocation("Hyderabad");
        u.setLatitude(new BigDecimal("17.385044"));
        u.setLongitude(new BigDecimal("78.486671"));
        return users.save(u);
    }

    public static Listing createListing(ListingRepository listings, CategoryRepository categories,
                                        User seller, String materialName, BigDecimal quantity, Unit unit,
                                        BigDecimal pricePerUnit, String quality) {
        Listing l = new Listing();
        l.setSeller(seller);
        l.setMaterialName(materialName);
        l.setDescription(materialName + " test description");
        l.setQuantity(quantity);
        l.setUnit(unit);
        l.setQuality(quality);
        l.setPricePerUnit(pricePerUnit);
        l.setCurrency("INR");
        l.setLocation("Hyderabad");
        l.setLatitude(new BigDecimal("17.385044"));
        l.setLongitude(new BigDecimal("78.486671"));
        l.setAvailability(ListingAvailability.AVAILABLE);
        l.setStatus(ListingStatus.ACTIVE);
        l.setClassificationMethod("NONE");
        categories.findByNameIgnoreCase("Biomass").ifPresent(l::setCategory);
        return listings.save(l);
    }

    public static ProcurementRequest createRequest(ProcurementRequestRepository requests, User buyer,
                                                   String materialName, BigDecimal quantity, Unit unit,
                                                   BigDecimal maxPrice, BigDecimal maxDistanceKm, String quality) {
        ProcurementRequest r = new ProcurementRequest();
        r.setBuyer(buyer);
        r.setMaterialName(materialName);
        r.setQuantity(quantity);
        r.setUnit(unit);
        r.setMaxPricePerUnit(maxPrice);
        r.setMaxDistanceKm(maxDistanceKm);
        r.setQuality(quality);
        r.setLocation("Hyderabad");
        r.setLatitude(new BigDecimal("17.385044"));
        r.setLongitude(new BigDecimal("78.486671"));
        r.setStatus(ProcurementRequestStatus.ACTIVE);
        return requests.save(r);
    }

    /** Truncate all business tables in FK-safe order. */
    public static void cleanDatabase(org.springframework.jdbc.core.JdbcTemplate jdbc) {
        jdbc.execute("TRUNCATE agent_execution_logs, carbon_impacts, transactions, inquiries, matches, "
                + "notifications, procurement_requests, listings, users RESTART IDENTITY CASCADE");
    }

}
