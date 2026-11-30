package com.ecoloop.controller;

import com.ecoloop.dto.InquiryRequest;
import com.ecoloop.dto.InquiryResponse;
import com.ecoloop.dto.ReplyInquiryRequest;
import com.ecoloop.service.InquiryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Inquiries")
@RestController
@RequestMapping("/api/inquiries")
@RequiredArgsConstructor
public class InquiryController {

    private final InquiryService inquiryService;

    @Operation(summary = "Send an inquiry about a listing (buyer) — seller gets notified")
    @PostMapping("/listing/{listingId}")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public InquiryResponse create(@PathVariable Long listingId, @Valid @RequestBody InquiryRequest request) {
        return inquiryService.create(listingId, request);
    }

    @Operation(summary = "My inquiries (buyer)")
    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('BUYER','ADMIN')")
    public List<InquiryResponse> mine() {
        return inquiryService.myInquiries();
    }

    @Operation(summary = "Inquiries on my listings (seller)")
    @GetMapping("/seller")
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    public List<InquiryResponse> sellerInquiries() {
        return inquiryService.sellerInquiries();
    }

    @Operation(summary = "Reply to an inquiry (seller)")
    @PostMapping("/{id}/reply")
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    public InquiryResponse reply(@PathVariable Long id, @Valid @RequestBody ReplyInquiryRequest request) {
        return inquiryService.reply(id, request);
    }
}
