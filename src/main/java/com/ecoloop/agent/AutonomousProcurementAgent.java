package com.ecoloop.agent;

/**
 * AGENT 6 — Autonomous Procurement (the main innovation).
 * Continuously matches active buyer procurement requests against marketplace
 * listings: filters incompatible candidates, ranks with the Recommendation
 * Agent, persists matches (idempotent), sends notifications and logs every
 * execution. Runs on listing/request events AND on a periodic sweep.
 */
public interface AutonomousProcurementAgent {

    /** Match a newly published listing against all active requests. */
    AgentRunResult runForListing(Long listingId, String trigger);

    /** Match a created/updated procurement request against active listings. */
    AgentRunResult runForRequest(Long requestId, String trigger);

    /** Periodic sweep: every active request against every active listing. */
    AgentRunResult runPeriodicSweep();
}
