package com.stagefront.userservice.controller;

import com.stagefront.userservice.dto.ApiResponse;
import com.stagefront.userservice.dto.UserProfileRequest;
import com.stagefront.userservice.dto.UserProfileResponse;
import com.stagefront.userservice.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users")
@Tag(name = "User Profiles", description = "User profile management APIs")
@SecurityRequirement(name = "bearerAuth")
public class UserProfileController {

    private final UserProfileService service;

    public UserProfileController(UserProfileService service) {
        this.service = service;
    }

    // ─── Own profile ───────────────────────────────────────────────────────────

    @Operation(summary = "Get my profile", description = "Returns the authenticated user's profile")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getMyProfile(
            @RequestHeader("X-User-Email") String email) {
        UserProfileResponse profile = service.getProfileByEmail(email);
        return ResponseEntity.ok(ApiResponse.ok("Profile retrieved", profile));
    }

    @Operation(summary = "Create my profile", description = "Creates a profile for the authenticated user (idempotent)")
    @PostMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> createMyProfile(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role,
            @RequestHeader(value = "X-Auth-User-Id", required = false, defaultValue = "0") Long authUserId) {
        UserProfileResponse profile = service.createProfile(authUserId, email, role);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Profile created", profile));
    }

    @Operation(summary = "Update my profile", description = "Updates the authenticated user's own profile")
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateMyProfile(
            @RequestHeader("X-User-Email") String email,
            @Valid @RequestBody UserProfileRequest request) {
        UserProfileResponse updated = service.updateProfile(email, request);
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", updated));
    }

    // ─── By ID ─────────────────────────────────────────────────────────────────

    @Operation(summary = "Get profile by ID", description = "Returns a specific user profile by ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Profile retrieved", service.getProfileById(id)));
    }

    @Operation(summary = "Get profile by authUserId", description = "Looks up profile by Auth Service user ID")
    @GetMapping("/auth/{authUserId}")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getByAuthUserId(@PathVariable Long authUserId) {
        return ResponseEntity.ok(ApiResponse.ok("Profile retrieved", service.getProfileByAuthUserId(authUserId)));
    }

    // ─── Admin endpoints ───────────────────────────────────────────────────────

    @Operation(summary = "List all profiles [ADMIN]", description = "Returns all user profiles (ADMIN only)")
    @GetMapping
    public ResponseEntity<ApiResponse<List<UserProfileResponse>>> getAll(
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("ADMIN role required", 403));
        }
        return ResponseEntity.ok(ApiResponse.ok("Profiles retrieved", service.getAllProfiles()));
    }

    @Operation(summary = "Update profile by ID [ADMIN]", description = "Admin updates any user's profile")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateById(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody UserProfileRequest request) {
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("ADMIN role required", 403));
        }
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", service.updateProfileById(id, request)));
    }

    @Operation(summary = "Deactivate profile [ADMIN]", description = "Soft-deletes a user profile (sets isActive=false)")
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<Void>> deactivate(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("ADMIN role required", 403));
        }
        service.deactivateProfile(id);
        return ResponseEntity.ok(ApiResponse.ok("Profile deactivated", null));
    }

    @Operation(summary = "Delete profile [ADMIN]", description = "Permanently deletes a user profile")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("ADMIN role required", 403));
        }
        service.deleteProfile(id);
        return ResponseEntity.ok(ApiResponse.ok("Profile deleted", null));
    }
}
