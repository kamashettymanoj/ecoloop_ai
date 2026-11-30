package com.ecoloop.controller;

import com.ecoloop.dto.TransactionRequest;
import com.ecoloop.dto.TransactionResponse;
import com.ecoloop.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Transactions")
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @Operation(summary = "Create a transaction (buyer confirms a deal)")
    @PostMapping
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse create(@Valid @RequestBody TransactionRequest request) {
        return transactionService.create(request);
    }

    @Operation(summary = "My transaction history (buyer purchases / seller sales)")
    @GetMapping
    public List<TransactionResponse> history() {
        return transactionService.myHistory();
    }

    @Operation(summary = "Mark transaction complete — carbon impact is calculated")
    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public TransactionResponse complete(@PathVariable Long id) {
        return transactionService.complete(id);
    }

    @Operation(summary = "Cancel a transaction")
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('BUYER','SELLER','ADMIN')")
    public void cancel(@PathVariable Long id) {
        transactionService.cancel(id);
    }
}
