package com.ecoloop.scheduler;

import com.ecoloop.agent.AutonomousProcurementAgent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodic trigger of the Autonomous Procurement Agent (safety net that
 * catches everything the event triggers miss — e.g. listings published
 * while the app was down). Interval configurable via
 * ecoloop.agent.scheduled-sweep-ms (default 5 minutes).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcurementScheduler {

    private final AutonomousProcurementAgent agent;

    @Value("${ecoloop.agent.enabled:true}")
    private boolean enabled;

    @Scheduled(fixedDelayString = "${ecoloop.agent.scheduled-sweep-ms:300000}")
    public void periodicSweep() {
        if (!enabled) {
            return;
        }
        try {
            log.info("Autonomous agent: SCHEDULED sweep started");
            var result = agent.runPeriodicSweep();
            log.info("Autonomous agent: SCHEDULED sweep finished status={} matchesCreated={} notificationsSent={}",
                    result.status(), result.matchesCreated(), result.notificationsSent());
        } catch (Exception ex) {
            log.error("Autonomous agent scheduled sweep failed: {}", ex.getMessage());
        }
    }
}
