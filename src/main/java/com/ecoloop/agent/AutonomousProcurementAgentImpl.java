package com.ecoloop.agent;

import com.ecoloop.ai.AiProvider;
import com.ecoloop.ai.AiProviderFactory;
import com.ecoloop.entity.*;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.*;
import com.ecoloop.service.NotificationService;
import com.ecoloop.util.HaversineUtil;
import com.ecoloop.util.TextUtil;
import com.ecoloop.util.UnitConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AGENT 6 — Autonomous Procurement (MAIN INNOVATION).
 *
 * Workflow per spec:
 *   active requests × candidate listings → compatibility filtering
 *   (material, quantity, quality, price, distance, availability) →
 *   Recommendation Agent score → persist Match (idempotent) →
 *   NotificationService (buyer NEW_MATCH + seller SELLER_MATCH) →
 *   AgentExecutionLog for auditability.
 *
 * Triggers: ListingPublishedEvent / ProcurementRequestEvent (immediate,
 * async) and a @Scheduled periodic sweep. Duplicates are impossible:
 * matches table has UNIQUE(request_id, listing_id) and notifications have
 * UNIQUE dedupe keys. Failures are isolated per pair and logged — one bad
 * pair never aborts the whole run; transient AI failures are retried by the
 * provider and degrade to the deterministic local engine.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AutonomousProcurementAgentImpl implements AutonomousProcurementAgent {

    private final ProcurementRequestRepository requestRepository;
    private final ListingRepository listingRepository;
    private final MatchRepository matchRepository;
    private final NotificationService notificationService;
    private final RecommendationAgent recommendationAgent;
    private final AiProviderFactory providerFactory;
    private final AgentExecutionLogRepository logRepository;
    private final PlatformTransactionManager transactionManager;

    @Value("${ecoloop.ai.local.similarity-threshold:0.35}")
    private double similarityThreshold;

    @Value("${ecoloop.agent.min-match-score:40}")
    private double minMatchScore;

    /**
     * Each request×listing pair is processed in its OWN transaction
     * (REQUIRES_NEW). This keeps concurrent/duplicate failures contained:
     * a unique-constraint race or notification failure can never mark the
     * surrounding sweep transaction rollback-only.
     */
    private TransactionTemplate pairTransaction() {
        TransactionTemplate tt = new TransactionTemplate(transactionManager);
        tt.setPropagationBehavior(TransactionTemplate.PROPAGATION_REQUIRES_NEW);
        return tt;
    }

    // ---------------- public entry points ----------------

    @Override
    @Transactional
    public AgentRunResult runForListing(Long listingId, String trigger) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new NotFoundException("Listing not found: " + listingId));
        if (listing.getStatus() != ListingStatus.ACTIVE
                || listing.getAvailability() != ListingAvailability.AVAILABLE) {
            return AgentRunResult.skipped("Listing " + listingId + " is not active/available");
        }
        List<ProcurementRequest> requests = requestRepository.findActive(ProcurementRequestStatus.ACTIVE);
        return execute(listing, requests, trigger);
    }

    @Override
    @Transactional
    public AgentRunResult runForRequest(Long requestId, String trigger) {
        ProcurementRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Procurement request not found: " + requestId));
        if (request.getStatus() != ProcurementRequestStatus.ACTIVE) {
            return AgentRunResult.skipped("Request " + requestId + " is not active");
        }
        List<Listing> listings = listingRepository.findMatchCandidates(
                ListingStatus.ACTIVE, ListingAvailability.AVAILABLE, BigDecimal.ZERO);
        return executeForRequest(request, listings, trigger);
    }

    @Override
    @Transactional
    public AgentRunResult runPeriodicSweep() {
        List<ProcurementRequest> requests = requestRepository.findActive(ProcurementRequestStatus.ACTIVE);
        List<Listing> listings = listingRepository.findMatchCandidates(
                ListingStatus.ACTIVE, ListingAvailability.AVAILABLE, BigDecimal.ZERO);
        int matches = 0;
        int notifications = 0;
        List<String> errors = new ArrayList<>();
        for (ProcurementRequest request : requests) {
            for (Listing listing : listings) {
                try {
                    MatchResult r = tryMatch(request, listing);
                    matches += r.matchCreated() ? 1 : 0;
                    notifications += r.notificationsSent();
                } catch (Exception ex) {
                    errors.add("request " + request.getId() + " × listing " + listing.getId()
                            + ": " + ex.getMessage());
                }
            }
        }
        String status = errors.isEmpty() ? "SUCCESS" : "PARTIAL";
        persistLog("AutonomousProcurementAgent", "SCHEDULED", status, requests.size(),
                listings.size(), matches, notifications, errors);
        return new AgentRunResult(status, requests.size(), listings.size(), matches, notifications,
                errors.isEmpty() ? null : String.join("; ", errors));
    }

    // ---------------- internals ----------------

    private AgentRunResult execute(Listing listing, List<ProcurementRequest> requests, String trigger) {
        int matches = 0;
        int notifications = 0;
        List<String> errors = new ArrayList<>();
        for (ProcurementRequest request : requests) {
            try {
                MatchResult r = tryMatch(request, listing);
                matches += r.matchCreated() ? 1 : 0;
                notifications += r.notificationsSent();
            } catch (Exception ex) {
                errors.add("request " + request.getId() + ": " + ex.getMessage());
                log.warn("Matching failed for request {} × listing {}: {}",
                        request.getId(), listing.getId(), ex.getMessage());
            }
        }
        String status = errors.isEmpty() ? "SUCCESS" : "PARTIAL";
        persistLog("AutonomousProcurementAgent", trigger, status, requests.size(), 1,
                matches, notifications, errors);
        return new AgentRunResult(status, requests.size(), 1, matches, notifications,
                errors.isEmpty() ? null : String.join("; ", errors));
    }

    private AgentRunResult executeForRequest(ProcurementRequest request, List<Listing> listings, String trigger) {
        int matches = 0;
        int notifications = 0;
        List<String> errors = new ArrayList<>();
        for (Listing listing : listings) {
            try {
                MatchResult r = tryMatch(request, listing);
                matches += r.matchCreated() ? 1 : 0;
                notifications += r.notificationsSent();
            } catch (Exception ex) {
                errors.add("listing " + listing.getId() + ": " + ex.getMessage());
                log.warn("Matching failed for request {} × listing {}: {}",
                        request.getId(), listing.getId(), ex.getMessage());
            }
        }
        String status = errors.isEmpty() ? "SUCCESS" : "PARTIAL";
        persistLog("AutonomousProcurementAgent", trigger, status, 1, listings.size(),
                matches, notifications, errors);
        return new AgentRunResult(status, 1, listings.size(), matches, notifications,
                errors.isEmpty() ? null : String.join("; ", errors));
    }

    private record MatchResult(boolean matchCreated, int notificationsSent) {
    }

    /**
     * Compatibility check → recommendation score → idempotent persist →
     * notifications. Returns whether a match was created.
     * Runs inside the pair's own REQUIRES_NEW transaction.
     */
    private MatchResult tryMatch(ProcurementRequest request, Listing listing) {
        return pairTransaction().execute(status -> {
            Compatibility compat = checkCompatibility(request, listing);
            if (!compat.ok()) {
                return new MatchResult(false, 0);
            }
            if (matchRepository.existsByProcurementRequestIdAndListingId(request.getId(), listing.getId())) {
                return new MatchResult(false, 0); // idempotent — duplicate match impossible
            }

            MatchScore score = recommendationAgent.score(request, listing);
            if (score.score().doubleValue() < minMatchScore) {
                return new MatchResult(false, 0);
            }

            Match match = new Match();
            match.setProcurementRequest(request);
            match.setListing(listing);
            match.setMatchScore(score.score());
            match.setScoreBreakdown(score.breakdown());
            try {
                matchRepository.save(match);
            } catch (DataIntegrityViolationException ex) {
                // concurrent duplicate — contained within this pair's transaction
                log.debug("Duplicate match suppressed by constraint (request={}, listing={})",
                        request.getId(), listing.getId());
                return new MatchResult(false, 0);
            }

            int sent = 0;
            // Buyer: NEW_MATCH notification (deduped by key)
            Notification n1 = notificationService.create(request.getBuyer().getId(), NotificationType.NEW_MATCH,
                    "New match: " + listing.getMaterialName(),
                    String.format("A listing matching your request '%s' scored %.1f%%. Seller: %s (%s).",
                            request.getMaterialName(), score.score().doubleValue(),
                            listing.getSeller().getName(), listing.getLocation() == null ? "location unknown" : listing.getLocation()),
                    "/buyer/recommendations?requestId=" + request.getId(),
                    "match:" + request.getId() + ":" + listing.getId());
            if (n1 != null) {
                sent++;
            }
            // Seller: SELLER_MATCH notification (deduped by key)
            Notification n2 = notificationService.create(listing.getSeller().getId(), NotificationType.SELLER_MATCH,
                    "Your listing matched a procurement request",
                    String.format("Your listing '%s' matched buyer %s's request for %s %s.",
                            listing.getMaterialName(), request.getBuyer().getName(),
                            request.getQuantity(), request.getUnit()),
                    "/seller/listings?listingId=" + listing.getId(),
                    "seller_match:" + request.getId() + ":" + listing.getId());
            if (n2 != null) {
                sent++;
            }
            return new MatchResult(true, sent);
        });
    }

    /**
     * Deterministic business compatibility — the filtering step of the
     * autonomous workflow. Every criterion must pass.
     */
    private Compatibility checkCompatibility(ProcurementRequest request, Listing listing) {
        AiProvider provider = providerFactory.get();
        try {
            // 1. Material compatibility (semantic similarity)
            String reqDoc = request.getMaterialName();
            String listDoc = listing.getMaterialName();
            if (listing.getClassifiedMaterial() != null) {
                listDoc = listing.getClassifiedMaterial() + " " + listDoc;
            }
            double sim;
            try {
                sim = provider.similarity(reqDoc, listDoc);
            } catch (Exception ex) {
                log.warn("Similarity failed for request {} × listing {} (fallback to local): {}",
                        request.getId(), listing.getId(), ex.getMessage());
                sim = providerFactory.get().similarity(reqDoc, listDoc); // local fallback (OpenAI impl already falls back internally)
            }
            if (sim < similarityThreshold) {
                return Compatibility.failed("material similarity " + String.format("%.2f", sim)
                        + " below threshold " + similarityThreshold);
            }

            // 2. Quantity compatibility (with unit conversion)
            BigDecimal available = UnitConverter.convert(listing.getQuantity(),
                    listing.getUnit(), request.getUnit());
            if (available == null || available.compareTo(request.getQuantity()) < 0) {
                return Compatibility.failed("quantity " + listing.getQuantity() + " " + listing.getUnit()
                        + " < requested " + request.getQuantity() + " " + request.getUnit());
            }

            // 3. Price compatibility (seller-defined price must be ≤ buyer budget)
            BigDecimal price = UnitConverter.convertRate(listing.getPricePerUnit(),
                    listing.getUnit(), request.getUnit());
            if (price == null || price.compareTo(request.getMaxPricePerUnit()) > 0) {
                return Compatibility.failed("price " + listing.getPricePerUnit() + " " + listing.getUnit()
                        + " > budget " + request.getMaxPricePerUnit() + " " + request.getUnit());
            }

            // 4. Distance compatibility (haversine; unverifiable = incompatible when request has coords)
            if (request.getLatitude() != null && request.getLongitude() != null) {
                if (listing.getLatitude() == null || listing.getLongitude() == null) {
                    return Compatibility.failed("listing has no location to verify distance");
                }
                Double distance = HaversineUtil.distanceKm(request.getLatitude(), request.getLongitude(),
                        listing.getLatitude(), listing.getLongitude());
                if (distance != null && distance > request.getMaxDistanceKm().doubleValue()) {
                    return Compatibility.failed(String.format("distance %.1f km > max %.1f km",
                            distance, request.getMaxDistanceKm().doubleValue()));
                }
            }

            // 5. Quality compatibility (when both declared)
            if (request.getQuality() != null && !request.getQuality().isBlank()
                    && listing.getQuality() != null && !listing.getQuality().isBlank()) {
                String reqQ = TextUtil.normalize(request.getQuality());
                String listQ = TextUtil.normalize(listing.getQuality());
                if (!reqQ.contains(listQ) && !listQ.contains(reqQ)) {
                    return Compatibility.failed("quality '" + listing.getQuality()
                            + "' does not satisfy '" + request.getQuality() + "'");
                }
            }

            // 6. Availability compatibility (enforced by candidate query, double-checked)
            if (listing.getAvailability() != ListingAvailability.AVAILABLE
                    || listing.getStatus() != ListingStatus.ACTIVE) {
                return Compatibility.failed("listing not available");
            }

            return Compatibility.passed();
        } catch (Exception ex) {
            log.warn("Compatibility check failed for request {} × listing {}: {}",
                    request.getId(), listing.getId(), ex.getMessage());
            return Compatibility.failed("compatibility check error: " + ex.getMessage());
        }
    }

    private record Compatibility(boolean ok, String reason) {
        static Compatibility passed() {
            return new Compatibility(true, null);
        }

        static Compatibility failed(String reason) {
            return new Compatibility(false, reason);
        }
    }

    private void persistLog(String agentType, String trigger, String status, int requests,
                            int listings, int matches, int notifications, List<String> errors) {
        try {
            AgentExecutionLog logEntry = new AgentExecutionLog();
            logEntry.setAgentType(agentType);
            logEntry.setTriggerType(trigger);
            logEntry.setStatus(status);
            logEntry.setRequestsConsidered(requests);
            logEntry.setMatchesCreated(matches);
            logEntry.setNotificationsSent(notifications);
            logEntry.setDetails(Map.of(
                    "listingsConsidered", listings,
                    "trigger", trigger,
                    "provider", providerFactory.activeLabel(),
                    "errors", new ArrayList<>(errors)));
            if (!errors.isEmpty()) {
                logEntry.setErrorMessage(String.join("; ", errors));
            }
            logEntry.setFinishedAt(OffsetDateTime.now());
            logRepository.save(logEntry);
        } catch (Exception ex) {
            log.warn("Failed to persist agent execution log: {}", ex.getMessage());
        }
    }
}
