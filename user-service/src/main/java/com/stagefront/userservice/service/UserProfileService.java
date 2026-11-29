package com.stagefront.userservice.service;

import com.stagefront.userservice.dto.UserProfileRequest;
import com.stagefront.userservice.dto.UserProfileResponse;
import com.stagefront.userservice.entity.UserProfile;
import com.stagefront.userservice.exception.DuplicateResourceException;
import com.stagefront.userservice.exception.ResourceNotFoundException;
import com.stagefront.userservice.repository.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserProfileService {

    private final UserProfileRepository repo;

    public UserProfileService(UserProfileRepository repo) {
        this.repo = repo;
    }

    /** Create a profile (called on first login / registration sync) */
    @Transactional
    public UserProfileResponse createProfile(Long authUserId, String email, String role) {
        if (repo.findByAuthUserId(authUserId).isPresent()) {
            // idempotent — return existing
            return UserProfileResponse.from(repo.findByAuthUserId(authUserId).get());
        }
        if (repo.existsByEmail(email)) {
            throw new DuplicateResourceException("Profile already exists for email: " + email);
        }
        UserProfile p = new UserProfile();
        p.setAuthUserId(authUserId);
        p.setEmail(email);
        p.setRole(role);
        p.setIsActive(true);
        return UserProfileResponse.from(repo.save(p));
    }

    /** Get own profile by email (from JWT) */
    @Transactional(readOnly = true)
    public UserProfileResponse getProfileByEmail(String email) {
        UserProfile p = repo.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found for email: " + email));
        return UserProfileResponse.from(p);
    }

    /** Get profile by ID */
    @Transactional(readOnly = true)
    public UserProfileResponse getProfileById(Long id) {
        UserProfile p = repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found with id: " + id));
        return UserProfileResponse.from(p);
    }

    /** Get profile by authUserId */
    @Transactional(readOnly = true)
    public UserProfileResponse getProfileByAuthUserId(Long authUserId) {
        UserProfile p = repo.findByAuthUserId(authUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found for authUserId: " + authUserId));
        return UserProfileResponse.from(p);
    }

    /** List all profiles — ADMIN only */
    @Transactional(readOnly = true)
    public List<UserProfileResponse> getAllProfiles() {
        return repo.findAll().stream()
                .map(UserProfileResponse::from)
                .collect(Collectors.toList());
    }

    /** Update own profile */
    @Transactional
    public UserProfileResponse updateProfile(String email, UserProfileRequest req) {
        UserProfile p = repo.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found for email: " + email));
        applyUpdate(p, req);
        return UserProfileResponse.from(repo.save(p));
    }

    /** Update any profile by ID — ADMIN only */
    @Transactional
    public UserProfileResponse updateProfileById(Long id, UserProfileRequest req) {
        UserProfile p = repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found with id: " + id));
        applyUpdate(p, req);
        return UserProfileResponse.from(repo.save(p));
    }

    /** Soft delete — ADMIN only */
    @Transactional
    public void deactivateProfile(Long id) {
        UserProfile p = repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found with id: " + id));
        p.setIsActive(false);
        repo.save(p);
    }

    /** Hard delete — ADMIN only */
    @Transactional
    public void deleteProfile(Long id) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("Profile not found with id: " + id);
        }
        repo.deleteById(id);
    }

    private void applyUpdate(UserProfile p, UserProfileRequest req) {
        if (req.getFullName() != null)        p.setFullName(req.getFullName());
        if (req.getPhoneNumber() != null)     p.setPhoneNumber(req.getPhoneNumber());
        if (req.getProfilePictureUrl() != null) p.setProfilePictureUrl(req.getProfilePictureUrl());
        if (req.getBio() != null)             p.setBio(req.getBio());
        if (req.getCity() != null)            p.setCity(req.getCity());
        if (req.getCountry() != null)         p.setCountry(req.getCountry());
    }
}
