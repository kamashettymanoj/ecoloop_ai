package com.ecoloop.controller;

import com.ecoloop.dto.MatchResponse;
import com.ecoloop.service.MatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Matches & Recommendations")
@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;

    @Operation(summary = "My matches/recommendations (buyer) — optionally filtered by request")
    @GetMapping
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public List<MatchResponse> myMatches(@RequestParam(required = false) Long requestId) {
        return matchService.myMatches(requestId);
    }

    @Operation(summary = "Recommendations for a buyer (alias of /api/matches)")
    @GetMapping("/recommendations")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public List<MatchResponse> recommendations(@RequestParam(required = false) Long requestId) {
        return matchService.myMatches(requestId);
    }

    @Operation(summary = "Mark a match as viewed (buyer)")
    @PostMapping("/{id}/view")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public MatchResponse markViewed(@PathVariable Long id) {
        return matchService.markViewed(id);
    }

    @Operation(summary = "Accept or reject a match (buyer)")
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public MatchResponse updateStatus(@PathVariable Long id, @RequestBody StatusRequest request) {
        return matchService.updateStatus(id, request.status());
    }

    public record StatusRequest(String status) {
    }
}
