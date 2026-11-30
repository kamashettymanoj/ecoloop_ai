package com.ecoloop.agent;

/** Outcome of one Autonomous Procurement Agent execution. */
public record AgentRunResult(
        String status,          // SUCCESS | SKIPPED | PARTIAL | FAILED
        int requestsConsidered,
        int listingsConsidered,
        int matchesCreated,
        int notificationsSent,
        String message
) {
    public static AgentRunResult skipped(String message) {
        return new AgentRunResult("SKIPPED", 0, 0, 0, 0, message);
    }
}
