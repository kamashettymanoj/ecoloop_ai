package com.ecoloop.controller;

import com.ecoloop.dto.ChangePasswordRequest;
import com.ecoloop.dto.UpdateProfileRequest;
import com.ecoloop.dto.UserProfileResponse;
import com.ecoloop.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Users")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    @Operation(summary = "Current authenticated user's profile")
    @GetMapping("/me")
    public UserProfileResponse me() {
        return authService.profile();
    }

    @Operation(summary = "Update the current user's profile")
    @PutMapping("/me")
    public UserProfileResponse updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return authService.updateProfile(request);
    }

    @Operation(summary = "Change the current user's password")
    @PostMapping("/me/change-password")
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
    }
}
