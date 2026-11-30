package com.ecoloop.service;

import com.ecoloop.dto.AnalyticsResponse;
import com.ecoloop.entity.*;
import com.ecoloop.entity.*;
import com.ecoloop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Admin analytics: platform-wide aggregates. */
@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final ProcurementRequestRepository requestRepository;
    private final MatchRepository matchRepository;
    private final TransactionRepository transactionRepository;
    private final CarbonImpactRepository carbonImpactRepository;

    @Transactional(readOnly = true)
    public AnalyticsResponse overview() {
        long totalUsers = userRepository.count();
        Map<String, Long> byCategory = listingRepository.findMatchCandidates(
                        ListingStatus.ACTIVE, ListingAvailability.AVAILABLE, BigDecimal.ZERO)
                .stream()
                .filter(l -> l.getCategory() != null)
                .collect(Collectors.groupingBy(l -> l.getCategory().getName(), Collectors.counting()));

        return new AnalyticsResponse(
                totalUsers,
                userRepository.countActiveByRole(Role.BUYER),
                userRepository.countActiveByRole(Role.SELLER),
                userRepository.countActiveByRole(Role.ADMIN),
                listingRepository.count(),
                listingRepository.countByStatusAndAvailability(ListingStatus.ACTIVE, ListingAvailability.AVAILABLE),
                listingRepository.countByStatusAndAvailability(ListingStatus.ACTIVE, ListingAvailability.SOLD),
                requestRepository.count(),
                requestRepository.countByStatus(ProcurementRequestStatus.ACTIVE),
                matchRepository.count(),
                transactionRepository.count(),
                transactionRepository.countByStatus(TransactionStatus.COMPLETED),
                transactionRepository.sumAllRevenue(),
                carbonImpactRepository.sumCo2Saved(),
                carbonImpactRepository.sumLandfillReduced(),
                carbonImpactRepository.sumTreesEquivalent(),
                List.of(),
                List.of(),
                byCategory);
    }
}
