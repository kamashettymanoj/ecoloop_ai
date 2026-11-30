package com.ecoloop.service;

import com.ecoloop.agent.MaterialClassificationAgent;
import com.ecoloop.dto.ListingRequest;
import com.ecoloop.dto.ListingResponse;
import com.ecoloop.entity.*;
import com.ecoloop.event.ListingPublishedEvent;
import com.ecoloop.exception.BadRequestException;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.CategoryRepository;
import com.ecoloop.repository.ListingRepository;
import com.ecoloop.repository.MaterialRepository;
import com.ecoloop.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Marketplace core: seller listing lifecycle (upload → classification →
 * publish), buyer browse/search, ownership-protected edit/delete.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ListingService {

    private final ListingRepository listingRepository;
    private final CategoryRepository categoryRepository;
    private final MaterialRepository materialRepository;
    private final StorageAdapter storageAdapter;
    private final MaterialClassificationAgent classificationAgent;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ListingResponse create(ListingRequest request, List<MultipartFile> images) {
        User seller = currentUser.get();
        if (seller.getRole() != Role.SELLER && seller.getRole() != Role.ADMIN) {
            throw new BadRequestException("Only sellers can publish listings");
        }
        Listing listing = new Listing();
        apply(request, listing);
        listing.setSeller(seller);
        if (images != null && !images.isEmpty()) {
            listing.setImages(storageAdapter.storeImages(images));
        }
        listing = listingRepository.save(listing);

        // AGENT 1 — Material Classification (persists standardized material/category).
        listing = classificationAgent.classifyListing(listing);

        // Autonomous Procurement: immediate matching on publication.
        if (listing.getStatus() == ListingStatus.ACTIVE) {
            eventPublisher.publishEvent(new ListingPublishedEvent(listing));
        }
        return ListingResponse.from(listing);
    }

    @Transactional(readOnly = true)
    public Page<ListingResponse> browse(String query, Long categoryId, String availability,
                                        int page, int size) {
        ListingAvailability avail = availability == null || availability.isBlank()
                ? ListingAvailability.AVAILABLE : parseAvailability(availability);
        PageRequest pr = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        String pattern = (query == null || query.isBlank()) ? null
                : "%" + query.trim().toLowerCase(java.util.Locale.ROOT) + "%";
        return listingRepository.search(ListingStatus.ACTIVE, List.of(avail),
                        categoryId, pattern, pr)
                .map(ListingResponse::from);
    }

    @Transactional(readOnly = true)
    public ListingResponse get(Long id) {
        return ListingResponse.from(listingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Listing not found: " + id)));
    }

    @Transactional(readOnly = true)
    public Page<ListingResponse> myListings(int page, int size) {
        return listingRepository
                .findBySellerIdOrderByCreatedAtDesc(currentUser.id(),
                        PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size))))
                .map(ListingResponse::from);
    }

    @Transactional
    public ListingResponse update(Long id, ListingRequest request, List<MultipartFile> images) {
        Listing listing = ownedListing(id);
        apply(request, listing);
        if (images != null && !images.isEmpty()) {
            listing.setImages(storageAdapter.storeImages(images));
        }
        listing = listingRepository.save(listing);
        if (listing.getStatus() == ListingStatus.ACTIVE) {
            eventPublisher.publishEvent(new ListingPublishedEvent(listing));
        }
        return ListingResponse.from(listing);
    }

    @Transactional
    public void delete(Long id) {
        Listing listing = ownedListing(id);
        for (String image : listing.getImages()) {
            storageAdapter.delete(image);
        }
        listingRepository.delete(listing);
    }

    /** Ownership check: only the listing's seller (or admin) may modify it. */
    private Listing ownedListing(Long id) {
        User current = currentUser.get();
        Listing listing = listingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Listing not found: " + id));
        if (!listing.getSeller().getId().equals(current.getId()) && current.getRole() != Role.ADMIN) {
            throw new com.ecoloop.exception.ForbiddenException("You can only manage your own listings");
        }
        return listing;
    }

    private void apply(ListingRequest request, Listing listing) {
        listing.setMaterialName(request.materialName().trim());
        if (request.categoryId() != null) {
            listing.setCategory(categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new BadRequestException("Category not found: " + request.categoryId())));
        } else {
            listing.setCategory(null);
        }
        listing.setDescription(request.description());
        listing.setQuantity(request.quantity());
        listing.setUnit(parseUnit(request.unit()));
        listing.setQuality(request.quality());
        listing.setPricePerUnit(request.pricePerUnit());
        listing.setCurrency(request.currency() == null ? "INR" : request.currency());
        listing.setLocation(request.location());
        listing.setLatitude(request.latitude());
        listing.setLongitude(request.longitude());
        listing.setAvailability(request.availability() == null || request.availability().isBlank()
                ? ListingAvailability.AVAILABLE : parseAvailability(request.availability()));
        listing.setStatus(request.status() == null || request.status().isBlank()
                ? ListingStatus.ACTIVE : parseStatus(request.status()));

        // keep the canonical material reference in sync when taxonomy matches
        materialRepository.findByNameIgnoreCase(request.materialName().trim())
                .ifPresent(m -> {
                    listing.setMaterial(m);
                    if (listing.getCategory() == null && m.getCategory() != null) {
                        listing.setCategory(m.getCategory());
                    }
                });
    }

    private Unit parseUnit(String raw) {
        try {
            return Unit.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            throw new BadRequestException("Invalid unit: " + raw + " (allowed: KG, TONNE, M3, LITRE, PIECE, BAG, ROLL)");
        }
    }

    private ListingAvailability parseAvailability(String raw) {
        try {
            return ListingAvailability.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            throw new BadRequestException("Invalid availability: " + raw);
        }
    }

    private ListingStatus parseStatus(String raw) {
        try {
            return ListingStatus.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            throw new BadRequestException("Invalid status: " + raw);
        }
    }
}
