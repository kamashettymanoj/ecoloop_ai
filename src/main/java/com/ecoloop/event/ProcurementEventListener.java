package com.ecoloop.event;

import com.ecoloop.agent.AutonomousProcurementAgent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Event-driven trigger for the Autonomous Procurement Agent:
 * near-immediate matching when a listing is published or a request is
 * created/updated, without blocking the API response.
 *
 * AFTER_COMMIT is essential: the async listener must only run once the
 * creating transaction has committed, otherwise the agent cannot see the
 * new listing/request (race with the open transaction).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "ecoloop.agent", name = "events-enabled", havingValue = "true", matchIfMissing = true)
public class ProcurementEventListener {

    private final AutonomousProcurementAgent agent;

    @Async("agentExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onListingPublished(ListingPublishedEvent event) {
        try {
            log.info("Autonomous agent: EVENT_LISTING for listing {}", event.listing().getId());
            agent.runForListing(event.listing().getId(), "EVENT_LISTING");
        } catch (Exception ex) {
            log.error("Autonomous agent failed on listing {}: {}",
                    event.listing().getId(), ex.getMessage());
        }
    }

    @Async("agentExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRequestChanged(ProcurementRequestEvent event) {
        try {
            log.info("Autonomous agent: EVENT_REQUEST for request {}", event.request().getId());
            agent.runForRequest(event.request().getId(), "EVENT_REQUEST");
        } catch (Exception ex) {
            log.error("Autonomous agent failed on request {}: {}",
                    event.request().getId(), ex.getMessage());
        }
    }
}
