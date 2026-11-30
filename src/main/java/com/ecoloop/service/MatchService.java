package com.ecoloop.service;

import com.ecoloop.dto.ListingResponse;
import com.ecoloop.dto.MatchResponse;
import com.ecoloop.dto.ProcurementRequestResponse;
import com.ecoloop.entity.Match;
import com.ecoloop.entity.MatchStatus;
import com.ecoloop.exception.BadRequestException;
import com.ecoloop.exception.ForbiddenException;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.MatchRepository;
import com.ecoloop.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Buyer's matches/recommendations with full request+listing data. */
@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public List<MatchResponse> myMatches(Long requestId) {
        return matchRepository.findForBuyer(currentUser.id(), requestId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public MatchResponse markViewed(Long matchId) {
        Match match = ownedMatch(matchId);
        match.setStatus(MatchStatus.VIEWED);
        return toResponse(matchRepository.save(match));
    }

    @Transactional
    public MatchResponse updateStatus(Long matchId, String rawStatus) {
        MatchStatus status = switch (rawStatus.toUpperCase()) {
            case "ACCEPTED" -> MatchStatus.ACCEPTED;
            case "REJECTED" -> MatchStatus.REJECTED;
            case "VIEWED" -> MatchStatus.VIEWED;
            default -> throw new BadRequestException("Invalid status (ACCEPTED | REJECTED | VIEWED)");
        };
        Match match = ownedMatch(matchId);
        match.setStatus(status);
        return toResponse(matchRepository.save(match));
    }

    private Match ownedMatch(Long matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new NotFoundException("Match not found: " + matchId));
        if (!match.getProcurementRequest().getBuyer().getId().equals(currentUser.id())) {
            throw new ForbiddenException("This match does not belong to you");
        }
        return match;
    }

    private MatchResponse toResponse(Match m) {
        return MatchResponse.from(m,
                ProcurementRequestResponse.from(m.getProcurementRequest(),
                        (int) matchRepository.countByProcurementRequestId(m.getProcurementRequest().getId())),
                ListingResponse.from(m.getListing()));
    }
}
