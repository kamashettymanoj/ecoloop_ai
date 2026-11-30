package com.ecoloop.service;

import com.ecoloop.dto.DashboardResponse;
import com.ecoloop.entity.*;
import com.ecoloop.repository.*;
import com.ecoloop.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dashboard data for BUYER, SELLER and ADMIN roles.
 * Every number comes from the database — no static/fake values.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final ProcurementRequestRepository requestRepository;
    private final MatchRepository matchRepository;
    private final TransactionRepository transactionRepository;
    private final InquiryRepository inquiryRepository;
    private final CarbonImpactRepository carbonImpactRepository;
    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public DashboardResponse forCurrentUser() {
        User user = currentUser.get();
        return switch (user.getRole()) {
            case BUYER -> buyerDashboard(user);
            case SELLER -> sellerDashboard(user);
            case ADMIN -> adminDashboard(user);
        };
    }

    private DashboardResponse buyerDashboard(User buyer) {
        Long id = buyer.getId();
        long activeRequests = requestRepository.countActiveByBuyerId(ProcurementRequestStatus.ACTIVE, id);
        long matches = matchRepository.countByProcurementRequestBuyerId(id);
        long transactions = transactionRepository.countByBuyerId(id);
        BigDecimal co2 = carbonImpactRepository.sumCo2SavedForUser(id);
        BigDecimal trees = carbonImpactRepository.sumTreesForUser(id);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("activeRequests", activeRequests);
        stats.put("matches", matches);
        stats.put("transactions", transactions);
        stats.put("co2SavedKg", co2);
        stats.put("treesEquivalent", trees);
        stats.put("notificationsUnread", notificationService.unreadCount(id));

        List<Map<String, Object>> recent = matchRepository.findForBuyer(id, null).stream()
                .limit(5)
                .map(m -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("type", "MATCH");
                    row.put("matchId", m.getId());
                    row.put("request", m.getProcurementRequest().getMaterialName());
                    row.put("listing", m.getListing().getMaterialName());
                    row.put("score", m.getMatchScore());
                    row.put("status", m.getStatus());
                    row.put("createdAt", m.getCreatedAt());
                    return row;
                })
                .toList();
        return new DashboardResponse("BUYER", notificationService.unreadCount(id), stats, recent);
    }

    private DashboardResponse sellerDashboard(User seller) {
        Long id = seller.getId();
        long activeListings = listingRepository.findBySellerId(id).stream()
                .filter(l -> l.getStatus() == ListingStatus.ACTIVE).count();
        long openInquiries = inquiryRepository.countByListingSellerIdAndStatus(id, InquiryStatus.OPEN);
        long sales = transactionRepository.countBySellerId(id);
        BigDecimal revenue = transactionRepository.sumRevenueForSeller(id);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("activeListings", activeListings);
        stats.put("openInquiries", openInquiries);
        stats.put("sales", sales);
        stats.put("revenue", revenue);
        stats.put("notificationsUnread", notificationService.unreadCount(id));

        List<Map<String, Object>> recent = inquiryRepository.findBySellerIdOrderByCreatedAtDesc(id).stream()
                .limit(5)
                .map(i -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("type", "INQUIRY");
                    row.put("inquiryId", i.getId());
                    row.put("listing", i.getListing().getMaterialName());
                    row.put("buyer", i.getBuyer().getName());
                    row.put("status", i.getStatus());
                    row.put("createdAt", i.getCreatedAt());
                    return row;
                })
                .toList();
        return new DashboardResponse("SELLER", notificationService.unreadCount(id), stats, recent);
    }

    private DashboardResponse adminDashboard(User admin) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("users", userRepository.count());
        stats.put("listings", listingRepository.count());
        stats.put("requests", requestRepository.count());
        stats.put("matches", matchRepository.count());
        stats.put("transactions", transactionRepository.count());
        stats.put("completedTransactions", transactionRepository.countByStatus(TransactionStatus.COMPLETED));
        stats.put("revenue", transactionRepository.sumAllRevenue());
        stats.put("co2SavedKg", carbonImpactRepository.sumCo2Saved());
        stats.put("landfillReducedKg", carbonImpactRepository.sumLandfillReduced());
        stats.put("treesEquivalent", carbonImpactRepository.sumTreesEquivalent());
        return new DashboardResponse("ADMIN", notificationService.unreadCount(admin.getId()), stats, List.of());
    }
}
