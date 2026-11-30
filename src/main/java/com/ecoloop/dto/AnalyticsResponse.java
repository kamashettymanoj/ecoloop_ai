package com.ecoloop.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Admin analytics snapshot. */
public record AnalyticsResponse(
        long totalUsers,
        long buyers,
        long sellers,
        long admins,
        long totalListings,
        long activeListings,
        long soldListings,
        long totalRequests,
        long activeRequests,
        long totalMatches,
        long totalTransactions,
        long completedTransactions,
        BigDecimal totalRevenue,
        BigDecimal co2SavedKg,
        BigDecimal landfillReducedKg,
        BigDecimal treesEquivalent,
        List<Map<String, Object>> recentListings,
        List<Map<String, Object>> recentTransactions,
        Map<String, Long> listingsByCategory
) {
}
