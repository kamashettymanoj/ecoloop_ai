package com.ecoloop.service;

import com.ecoloop.dto.InquiryRequest;
import com.ecoloop.dto.InquiryResponse;
import com.ecoloop.dto.ReplyInquiryRequest;
import com.ecoloop.entity.*;
import com.ecoloop.exception.BadRequestException;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.InquiryRepository;
import com.ecoloop.repository.ListingRepository;
import com.ecoloop.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Buyer → seller communication: buyers inquire about a listing, sellers
 * reply. The seller receives a BUYER_INQUIRY notification (deduped per
 * listing+buyer).
 */
@Service
@RequiredArgsConstructor
public class InquiryService {

    private final InquiryRepository inquiryRepository;
    private final ListingRepository listingRepository;
    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    @Transactional
    public InquiryResponse create(Long listingId, InquiryRequest request) {
        User buyer = currentUser.get();
        if (buyer.getRole() != Role.BUYER && buyer.getRole() != Role.ADMIN) {
            throw new BadRequestException("Only buyers can send inquiries");
        }
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new NotFoundException("Listing not found: " + listingId));
        if (listing.getSeller().getId().equals(buyer.getId())) {
            throw new BadRequestException("You cannot inquire about your own listing");
        }
        Inquiry inquiry = new Inquiry();
        inquiry.setListing(listing);
        inquiry.setBuyer(buyer);
        inquiry.setMessage(request.message().trim());
        inquiry = inquiryRepository.save(inquiry);

        notificationService.create(listing.getSeller().getId(), NotificationType.BUYER_INQUIRY,
                "New inquiry about " + listing.getMaterialName(),
                buyer.getName() + " is interested in your listing \"" + listing.getMaterialName() + "\".",
                "/seller/inquiries?listingId=" + listing.getId(),
                "inquiry:" + listing.getId() + ":" + buyer.getId());
        return InquiryResponse.from(inquiry);
    }

    @Transactional(readOnly = true)
    public List<InquiryResponse> myInquiries() {
        return inquiryRepository.findByBuyerIdOrderByCreatedAtDesc(currentUser.id())
                .stream().map(InquiryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<InquiryResponse> sellerInquiries() {
        return inquiryRepository.findBySellerIdOrderByCreatedAtDesc(currentUser.id())
                .stream().map(InquiryResponse::from).toList();
    }

    @Transactional
    public InquiryResponse reply(Long inquiryId, ReplyInquiryRequest request) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new NotFoundException("Inquiry not found: " + inquiryId));
        User seller = currentUser.get();
        if (!inquiry.getListing().getSeller().getId().equals(seller.getId())) {
            throw new com.ecoloop.exception.ForbiddenException("Only the listing seller can reply");
        }
        inquiry.setSellerReply(request.reply().trim());
        inquiry.setStatus(InquiryStatus.REPLIED);
        return InquiryResponse.from(inquiryRepository.save(inquiry));
    }
}
