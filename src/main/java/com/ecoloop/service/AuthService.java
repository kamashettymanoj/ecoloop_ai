package com.ecoloop.service;

import com.ecoloop.dto.*;
import com.ecoloop.entity.PasswordResetToken;
import com.ecoloop.entity.Role;
import com.ecoloop.entity.User;
import com.ecoloop.exception.BadRequestException;
import com.ecoloop.exception.ConflictException;
import com.ecoloop.exception.NotFoundException;
import com.ecoloop.repository.PasswordResetTokenRepository;
import com.ecoloop.repository.UserRepository;
import com.ecoloop.security.CurrentUser;
import com.ecoloop.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

/**
 * Registration, login, profile and password management.
 * Passwords are BCrypt-hashed; reset tokens are stored hashed and expiring.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final long RESET_TOKEN_TTL_MINUTES = 30;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final EmailSender emailSender;
    private final CurrentUser currentUser;

    @Value("${ecoloop.app.frontend-url}")
    private String frontendUrl;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        Role role = request.resolvedRole();
        if (role == Role.ADMIN) {
            throw new BadRequestException("Admin accounts cannot be self-registered");
        }
        if (userRepository.existsByEmail(request.email().toLowerCase().trim())) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(
                request.name().trim(),
                request.email().toLowerCase().trim(),
                passwordEncoder.encode(request.password()),
                role);
        user.setPhone(request.phone());
        user.setCompanyName(request.companyName());
        user.setLocation(request.location());
        user = userRepository.save(user);
        log.info("Registered {} account: {}", role, user.getEmail());
        return toAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().toLowerCase().trim())
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));
        if (!user.isActive()) {
            throw new BadRequestException("This account has been deactivated");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadRequestException("Invalid email or password");
        }
        return toAuthResponse(user);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        // Always return success whether or not the email exists (no user enumeration).
        userRepository.findByEmail(request.email().toLowerCase().trim()).ifPresent(user -> {
            byte[] raw = new byte[32];
            new SecureRandom().nextBytes(raw);
            String token = HexFormat.of().formatHex(raw);
            PasswordResetToken entity = new PasswordResetToken();
            entity.setUser(user);
            entity.setTokenHash(passwordEncoder.encode(token));
            entity.setExpiresAt(OffsetDateTime.now().plus(RESET_TOKEN_TTL_MINUTES, ChronoUnit.MINUTES));
            resetTokenRepository.save(entity);
            String link = frontendUrl + "/reset-password?token=" + token;
            emailSender.send(user.getEmail(), "EcoLoop AI — Reset your password",
                    "Hello " + user.getName() + ",\n\n"
                    + "You requested a password reset. Use this link within 30 minutes:\n"
                    + link + "\n\nIf you did not request this, ignore this email.");
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken entity = resetTokenRepository.findByTokenHash(passwordEncoder.encode(request.token()))
                .filter(t -> !t.isUsed())
                .orElseThrow(() -> new BadRequestException("Invalid or already-used reset token"));
        if (entity.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new BadRequestException("This reset token has expired");
        }
        User user = entity.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        entity.setUsed(true);
        userRepository.save(user);
        resetTokenRepository.save(entity);
        log.info("Password reset for {}", user.getEmail());
    }

    @Transactional(readOnly = true)
    public UserProfileResponse profile() {
        return toProfileResponse(currentUser.get());
    }

    @Transactional
    public UserProfileResponse updateProfile(UpdateProfileRequest request) {
        User user = currentUser.get();
        if (request.email() != null && !request.email().isBlank()) {
            String email = request.email().toLowerCase().trim();
            userRepository.findByEmail(email).ifPresent(other -> {
                if (!other.getId().equals(user.getId())) {
                    throw new ConflictException("An account with this email already exists");
                }
            });
            user.setEmail(email);
        }
        user.setName(request.name().trim());
        user.setPhone(request.phone());
        user.setCompanyName(request.companyName());
        user.setLocation(request.location());
        return toProfileResponse(userRepository.save(user));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = currentUser.get();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    private AuthResponse toAuthResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), user.getId(), user.getName(),
                user.getEmail(), user.getRole(), user.getCreatedAt());
    }

    private UserProfileResponse toProfileResponse(User user) {
        return new UserProfileResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone(),
                user.getCompanyName(), user.getLocation(), user.getLatitude(), user.getLongitude(),
                user.getRole(), user.isActive(), user.getCreatedAt());
    }
}
