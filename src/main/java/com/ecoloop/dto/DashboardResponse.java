package com.ecoloop.dto;

// import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Role-specific dashboard summary. Each section is backed by real queries —
 * dashboards never show fabricated numbers.
 */
public record DashboardResponse(
        String role,
        long notificationsUnread,
        Map<String, Object> stats,
        List<Map<String, Object>> recentItems
) {
}
