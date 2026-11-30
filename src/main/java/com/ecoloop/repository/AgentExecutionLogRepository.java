package com.ecoloop.repository;

import com.ecoloop.entity.AgentExecutionLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentExecutionLogRepository extends JpaRepository<AgentExecutionLog, Long> {
}
