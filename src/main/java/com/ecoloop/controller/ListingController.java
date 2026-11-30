package com.ecoloop.controller;

import com.ecoloop.dto.ListingRequest;
import com.ecoloop.dto.ListingResponse;
import com.ecoloop.service.ListingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "Listings")
@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;

    @Operation(summary = "Browse active marketplace listings (public)")
    @GetMapping
    public Page<ListingResponse> browse(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String availability,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return listingService.browse(query, categoryId, availability, page, size);
    }

    @Operation(summary = "Create a listing (seller) — material classification runs automatically")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ListingResponse create(@RequestPart("listing") @Valid ListingRequest request,
                                  @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return listingService.create(request, images);
    }

    @Operation(summary = "Listing details (public)")
    @GetMapping("/{id}")
    public ListingResponse get(@PathVariable Long id) {
        return listingService.get(id);
    }

    @Operation(summary = "Current seller's own listings")
    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    public Page<ListingResponse> mine(@RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "12") int size) {
        return listingService.myListings(page, size);
    }

    @Operation(summary = "Update a listing (own listing only)")
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    public ListingResponse update(@PathVariable Long id,
                                  @RequestPart("listing") @Valid ListingRequest request,
                                  @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return listingService.update(id, request, images);
    }

    @Operation(summary = "Delete a listing (own listing only)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        listingService.delete(id);
    }
}
