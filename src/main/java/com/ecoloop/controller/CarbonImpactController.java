package com.ecoloop.controller;

import com.ecoloop.dto.CarbonImpactResponse;
import com.ecoloop.service.CarbonImpactService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Carbon Impact")
@RestController
@RequestMapping("/api/carbon-impact")
@RequiredArgsConstructor
public class CarbonImpactController {

    private final CarbonImpactService carbonImpactService;

    @Operation(summary = "Environmental impact of a completed transaction")
    @GetMapping("/{transactionId}")
    public CarbonImpactResponse get(@PathVariable Long transactionId) {
        return carbonImpactService.getForTransaction(transactionId);
    }

    @Operation(summary = "Configurable impact factors (admin)")
    @GetMapping("/factors")
    public java.util.List<com.ecoloop.entity.CarbonFactor> factors() {
        return carbonImpactService.allFactors();
    }
}
