package com.ecoloop.controller;

import com.ecoloop.dto.AnalyticsResponse;
import com.ecoloop.dto.DashboardResponse;
import com.ecoloop.dto.UserProfileResponse;
import com.ecoloop.entity.Category;
import com.ecoloop.entity.Listing;
import com.ecoloop.entity.ListingStatus;
import com.ecoloop.entity.Role;
import com.ecoloop.entity.User;
import com.ecoloop.exception.BadRequestException;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.CategoryRepository;
import com.ecoloop.repository.ListingRepository;
import com.ecoloop.repository.UserRepository;
import com.ecoloop.security.CurrentUser;
import com.ecoloop.service.AnalyticsService;
import com.ecoloop.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin: user management, listing moderation, categories, analytics.
 * Every endpoint requires ROLE_ADMIN.
 */
@Tag(name = "Admin")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final AnalyticsService analyticsService;
    private final DashboardService dashboardService;
    private final CurrentUser currentUser;

    @Operation(summary = "All users")
    @GetMapping("/users")
    public List<UserProfileResponse> users(@RequestParam(required = false) String role) {
        Role filter = role == null || role.isBlank() ? null
                : parseRole(role);
        return userRepository.findFiltered(filter).stream()
                .map(u -> new UserProfileResponse(u.getId(), u.getName(), u.getEmail(), u.getPhone(),
                        u.getCompanyName(), u.getLocation(), u.getLatitude(), u.getLongitude(),
                        u.getRole(), u.isActive(), u.getCreatedAt()))
                .toList();
    }

    @Operation(summary = "Create a user (e.g. an admin account)")
    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserProfileResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email().toLowerCase().trim())) {
            throw new BadRequestException("An account with this email already exists");
        }
        User user = new User(request.name().trim(), request.email().toLowerCase().trim(),
                passwordEncoder.encode(request.password()), parseRole(request.role()));
        user.setPhone(request.phone());
        user.setCompanyName(request.companyName());
        user = userRepository.save(user);
        return profile(user);
    }

    @Operation(summary = "Activate or deactivate a user")
    @PatchMapping("/users/{id}/status")
    public UserProfileResponse setUserStatus(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
        if (user.getId().equals(currentUser.id()) && Boolean.FALSE.equals(body.get("active"))) {
            throw new BadRequestException("You cannot deactivate your own account");
        }
        user.setActive(Boolean.TRUE.equals(body.get("active")));
        return profile(userRepository.save(user));
    }

    @Operation(summary = "All listings (moderation view)")
    @GetMapping("/listings")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<com.ecoloop.dto.ListingResponse> listings() {
        return listingRepository.findAll().stream()
                .map(com.ecoloop.dto.ListingResponse::from)
                .toList();
    }

    @Operation(summary = "Activate or deactivate (hide) a listing")
    @PatchMapping("/listings/{id}/status")
    @org.springframework.transaction.annotation.Transactional
    public Listing setListingStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Listing listing = listingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Listing not found: " + id));
        String status = body.get("status");
        if (status == null || status.isBlank()) {
            throw new BadRequestException("status is required (ACTIVE | INACTIVE)");
        }
        try {
            listing.setStatus(ListingStatus.valueOf(status.toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid status: " + status);
        }
        return listingRepository.save(listing);
    }

    @Operation(summary = "Platform analytics")
    @GetMapping("/analytics")
    public AnalyticsResponse analytics() {
        return analyticsService.overview();
    }

    @Operation(summary = "Admin dashboard summary")
    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return dashboardService.forCurrentUser();
    }

    @Operation(summary = "List categories")
    @GetMapping("/categories")
    public List<Category> categories() {
        return categoryRepository.findAll();
    }

    private Role parseRole(String raw) {
        try {
            return Role.valueOf(raw.toUpperCase());
        } catch (Exception e) {
            throw new BadRequestException("Invalid role: " + raw);
        }
    }

    private UserProfileResponse profile(User u) {
        return new UserProfileResponse(u.getId(), u.getName(), u.getEmail(), u.getPhone(),
                u.getCompanyName(), u.getLocation(), u.getLatitude(), u.getLongitude(),
                u.getRole(), u.isActive(), u.getCreatedAt());
    }

    public record CreateUserRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank String role,
            @Size(max = 30) String phone,
            @Size(max = 160) String companyName
    ) {
    }
}
