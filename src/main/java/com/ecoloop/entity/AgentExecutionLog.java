package com.ecoloop.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

/** Audit log of every Autonomous Procurement Agent execution. */
@Entity
@Table(name = "agent_execution_logs")
@Getter
@Setter
@NoArgsConstructor
public class AgentExecutionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "agent_type", nullable = false, length = 60)
    private String agentType;

    /** EVENT_LISTING | EVENT_REQUEST | SCHEDULED */
    @Column(name = "trigger_type", nullable = false, length = 30)
    private String triggerType;

    @Column(nullable = false, length = 20)
    private String status; // SUCCESS | PARTIAL | FAILED

    @Column(name = "requests_considered", nullable = false)
    private int requestsConsidered;

    @Column(name = "matches_created", nullable = false)
    private int matchesCreated;

    @Column(name = "notifications_sent", nullable = false)
    private int notificationsSent;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private Map<String, Object> details;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "started_at", nullable = false, updatable = false)
    private OffsetDateTime startedAt;

    @Column(name = "finished_at")
    private OffsetDateTime finishedAt;
}
