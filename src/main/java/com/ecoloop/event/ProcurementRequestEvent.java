package com.ecoloop.event;

import com.ecoloop.entity.ProcurementRequest;

/** Published when a buyer creates or updates a procurement request. */
public record ProcurementRequestEvent(ProcurementRequest request) {
}
