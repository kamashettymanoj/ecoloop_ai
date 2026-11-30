package com.ecoloop.controller;

import com.ecoloop.dto.ProcurementRequestDto;
import com.ecoloop.dto.ProcurementRequestResponse;
import com.ecoloop.service.ProcurementRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Procurement Requests")
@RestController
@RequestMapping("/api/procurement-requests")
@RequiredArgsConstructor
public class ProcurementRequestController {

    private final ProcurementRequestService requestService;

    @Operation(summary = "Create a procurement request — the Autonomous Agent starts matching immediately")
    @PostMapping
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProcurementRequestResponse create(@Valid @RequestBody ProcurementRequestDto request) {
        return requestService.create(request);
    }

    @Operation(summary = "My procurement requests")
    @GetMapping
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public Page<ProcurementRequestResponse> mine(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "12") int size) {
        return requestService.myRequests(page, size);
    }

    @Operation(summary = "Request details")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public ProcurementRequestResponse get(@PathVariable Long id) {
        return requestService.get(id);
    }

    @Operation(summary = "Update a request")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public ProcurementRequestResponse update(@PathVariable Long id,
                                             @Valid @RequestBody ProcurementRequestDto request) {
        return requestService.update(id, request);
    }

    @Operation(summary = "Deactivate a request (stops autonomous matching)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable Long id) {
        requestService.deactivate(id);
    }

    @Operation(summary = "Reactivate a deactivated request")
    @PostMapping("/{id}/reactivate")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public ProcurementRequestResponse reactivate(@PathVariable Long id) {
        return requestService.reactivate(id);
    }
}
