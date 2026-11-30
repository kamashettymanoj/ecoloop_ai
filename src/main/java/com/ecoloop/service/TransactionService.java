package com.ecoloop.service;

import com.ecoloop.dto.TransactionRequest;
import com.ecoloop.dto.TransactionResponse;
import com.ecoloop.entity.*;
import com.ecoloop.exception.BadRequestException;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.ListingRepository;
import com.ecoloop.repository.MatchRepository;
import com.ecoloop.repository.ProcurementRequestRepository;
import com.ecoloop.repository.TransactionRepository;
import com.ecoloop.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Transactions / history: buyer confirms a deal on a listing; on completion
 * the Sustainability Impact Calculator runs and the listing is marked SOLD
 * (and the linked procurement request COMPLETED).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final ListingRepository listingRepository;
    private final ProcurementRequestRepository requestRepository;
    private final MatchRepository matchRepository;
    private final CarbonImpactService carbonImpactService;
    private final CurrentUser currentUser;

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        User buyer = currentUser.get();
        if (buyer.getRole() != Role.BUYER && buyer.getRole() != Role.ADMIN) {
            throw new BadRequestException("Only buyers can create transactions");
        }
        Listing listing = listingRepository.findById(request.listingId())
                .orElseThrow(() -> new NotFoundException("Listing not found: " + request.listingId()));
        if (listing.getSeller().getId().equals(buyer.getId())) {
            throw new BadRequestException("You cannot buy your own listing");
        }
        if (listing.getAvailability() == ListingAvailability.SOLD) {
            throw new BadRequestException("This listing has already been sold");
        }

        Transaction transaction = new Transaction();
        transaction.setListing(listing);
        transaction.setBuyer(buyer);
        transaction.setSeller(listing.getSeller());
        transaction.setQuantity(request.quantity());
        transaction.setUnit(listing.getUnit());
        transaction.setPricePerUnit(request.pricePerUnit());
        transaction.setTotalAmount(request.quantity().multiply(request.pricePerUnit())
                .setScale(2, RoundingMode.HALF_UP));
        transaction.setCurrency(listing.getCurrency());
        transaction.setStatus(TransactionStatus.CONFIRMED);

        if (request.procurementRequestId() != null) {
            ProcurementRequest req = requestRepository.findById(request.procurementRequestId())
                    .filter(r -> r.getBuyer().getId().equals(buyer.getId()))
                    .orElseThrow(() -> new BadRequestException("Procurement request not found for this buyer"));
            transaction.setProcurementRequest(req);
        }
        return TransactionResponse.from(transactionRepository.save(transaction));
    }

    /** Buyer marks the transaction complete; impact is calculated immediately. */
    @Transactional
    public TransactionResponse complete(Long transactionId) {
        Transaction transaction = ownedByCurrentUser(transactionId);
        if (transaction.getStatus() != TransactionStatus.CONFIRMED) {
            throw new BadRequestException("Only confirmed transactions can be completed");
        }
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setCompletedAt(OffsetDateTime.now());
        transaction = transactionRepository.save(transaction);

        Listing listing = transaction.getListing();
        listing.setAvailability(ListingAvailability.SOLD);
        listingRepository.save(listing);

        if (transaction.getProcurementRequest() != null) {
            ProcurementRequest request = transaction.getProcurementRequest();
            request.setStatus(ProcurementRequestStatus.COMPLETED);
            requestRepository.save(request);
        }

        // AGENT 6 (carbon) — sustainability impact for the completed reuse.
        try {
            carbonImpactService.calculateForTransaction(transaction.getId());
        } catch (Exception ex) {
            log.warn("Carbon impact calculation failed for transaction {}: {}",
                    transaction.getId(), ex.getMessage());
        }
        return TransactionResponse.from(transaction);
    }

    @Transactional
    public void cancel(Long transactionId) {
        Transaction transaction = ownedByCurrentUser(transactionId);
        if (transaction.getStatus() == TransactionStatus.COMPLETED) {
            throw new BadRequestException("Completed transactions cannot be cancelled");
        }
        transaction.setStatus(TransactionStatus.CANCELLED);
        transactionRepository.save(transaction);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> myHistory() {
        User user = currentUser.get();
        List<Transaction> transactions = switch (user.getRole()) {
            case SELLER -> transactionRepository.findBySellerIdOrderByCreatedAtDesc(user.getId());
            default -> transactionRepository.findByBuyerIdOrderByCreatedAtDesc(user.getId());
        };
        return transactions.stream().map(TransactionResponse::from).toList();
    }

    private Transaction ownedByCurrentUser(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new NotFoundException("Transaction not found: " + transactionId));
        User user = currentUser.get();
        boolean involved = transaction.getBuyer().getId().equals(user.getId())
                || transaction.getSeller().getId().equals(user.getId());
        if (!involved && user.getRole() != Role.ADMIN) {
            throw new com.ecoloop.exception.ForbiddenException("You are not part of this transaction");
        }
        return transaction;
    }
}
