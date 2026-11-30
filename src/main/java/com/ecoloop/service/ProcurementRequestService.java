package com.ecoloop.service;

import com.ecoloop.dto.ProcurementRequestDto;
import com.ecoloop.dto.ProcurementRequestResponse;
import com.ecoloop.entity.*;
import com.ecoloop.event.ProcurementRequestEvent;
import com.ecoloop.exception.BadRequestException;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.CategoryRepository;
import com.ecoloop.repository.MaterialRepository;
import com.ecoloop.repository.MatchRepository;
import com.ecoloop.repository.ProcurementRequestRepository;
import com.ecoloop.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Buyer procurement requirements: create / view / update / deactivate.
 * Creating or updating an ACTIVE request triggers the Autonomous
 * Procurement Agent immediately (event) — the buyer never has to
 * search manually afterwards.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProcurementRequestService {

    private final ProcurementRequestRepository requestRepository;
    private final MatchRepository matchRepository;
    private final CategoryRepository categoryRepository;
    private final MaterialRepository materialRepository;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ProcurementRequestResponse create(ProcurementRequestDto dto) {
        User buyer = currentUser.get();
        if (buyer.getRole() != Role.BUYER && buyer.getRole() != Role.ADMIN) {
            throw new BadRequestException("Only buyers can create procurement requests");
        }
        ProcurementRequest request = new ProcurementRequest();
        request.setBuyer(buyer);
        apply(dto, request);
        request.setStatus(ProcurementRequestStatus.ACTIVE);
        request = requestRepository.save(request);

        // Autonomous matching kicks in immediately for this request.
        eventPublisher.publishEvent(new ProcurementRequestEvent(request));
        return toResponse(request);
    }

    @Transactional(readOnly = true)
    public Page<ProcurementRequestResponse> myRequests(int page, int size) {
        return requestRepository
                .findByBuyerIdOrderByCreatedAtDesc(currentUser.id(),
                        PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size))))
                .map(r -> toResponse(r));
    }

    @Transactional(readOnly = true)
    public ProcurementRequestResponse get(Long id) {
        return toResponse(owned(id));
    }

    @Transactional
    public ProcurementRequestResponse update(Long id, ProcurementRequestDto dto) {
        ProcurementRequest request = owned(id);
        apply(dto, request);
        request = requestRepository.save(request);
        if (request.getStatus() == ProcurementRequestStatus.ACTIVE) {
            eventPublisher.publishEvent(new ProcurementRequestEvent(request));
        }
        return toResponse(request);
    }

    @Transactional
    public void deactivate(Long id) {
        ProcurementRequest request = owned(id);
        request.setStatus(ProcurementRequestStatus.DEACTIVATED);
        requestRepository.save(request);
    }

    @Transactional
    public ProcurementRequestResponse reactivate(Long id) {
        ProcurementRequest request = owned(id);
        request.setStatus(ProcurementRequestStatus.ACTIVE);
        request = requestRepository.save(request);
        eventPublisher.publishEvent(new ProcurementRequestEvent(request));
        return toResponse(request);
    }

    private ProcurementRequest owned(Long id) {
        User user = currentUser.get();
        ProcurementRequest request = requestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Procurement request not found: " + id));
        if (!request.getBuyer().getId().equals(user.getId()) && user.getRole() != Role.ADMIN) {
            throw new com.ecoloop.exception.ForbiddenException("You can only manage your own requests");
        }
        return request;
    }

    private void apply(ProcurementRequestDto dto, ProcurementRequest request) {
        request.setMaterialName(dto.materialName().trim());
        if (dto.categoryId() != null) {
            request.setCategory(categoryRepository.findById(dto.categoryId())
                    .orElseThrow(() -> new BadRequestException("Category not found: " + dto.categoryId())));
        }
        request.setQuantity(dto.quantity());
        request.setUnit(parseUnit(dto.unit()));
        request.setMaxPricePerUnit(dto.maxPricePerUnit());
        request.setMaxDistanceKm(dto.maxDistanceKm() == null ? new java.math.BigDecimal("100") : dto.maxDistanceKm());
        request.setFrequency(dto.frequency() == null || dto.frequency().isBlank()
                ? Frequency.ONE_TIME : parseFrequency(dto.frequency()));
        request.setQuality(dto.quality());
        request.setLocation(dto.location());
        request.setLatitude(dto.latitude());
        request.setLongitude(dto.longitude());
        request.setNotes(dto.notes());
        if (dto.status() != null && !dto.status().isBlank()) {
            request.setStatus(parseStatus(dto.status()));
        }
        materialRepository.findByNameIgnoreCase(dto.materialName().trim())
                .ifPresent(m -> {
                    if (request.getCategory() == null && m.getCategory() != null) {
                        request.setCategory(m.getCategory());
                    }
                });
    }

    private ProcurementRequestResponse toResponse(ProcurementRequest r) {
        int matchCount = (int) matchRepository.countByProcurementRequestId(r.getId());
        return ProcurementRequestResponse.from(r, matchCount);
    }

    private Unit parseUnit(String raw) {
        try {
            return Unit.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            throw new BadRequestException("Invalid unit: " + raw);
        }
    }

    private Frequency parseFrequency(String raw) {
        try {
            return Frequency.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            throw new BadRequestException("Invalid frequency: " + raw);
        }
    }

    private ProcurementRequestStatus parseStatus(String raw) {
        try {
            return ProcurementRequestStatus.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            throw new BadRequestException("Invalid status: " + raw);
        }
    }
}
