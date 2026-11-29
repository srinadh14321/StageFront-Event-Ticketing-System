package com.stagefront.userservice.dto;

import com.stagefront.userservice.entity.UserProfile;
import java.time.LocalDateTime;

public class UserProfileResponse {
    private Long id;
    private Long authUserId;
    private String email;
    private String fullName;
    private String phoneNumber;
    private String profilePictureUrl;
    private String bio;
    private String city;
    private String country;
    private String role;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static UserProfileResponse from(UserProfile p) {
        UserProfileResponse r = new UserProfileResponse();
        r.id = p.getId();
        r.authUserId = p.getAuthUserId();
        r.email = p.getEmail();
        r.fullName = p.getFullName();
        r.phoneNumber = p.getPhoneNumber();
        r.profilePictureUrl = p.getProfilePictureUrl();
        r.bio = p.getBio();
        r.city = p.getCity();
        r.country = p.getCountry();
        r.role = p.getRole();
        r.isActive = p.getIsActive();
        r.createdAt = p.getCreatedAt();
        r.updatedAt = p.getUpdatedAt();
        return r;
    }

    public Long getId() { return id; }
    public Long getAuthUserId() { return authUserId; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getProfilePictureUrl() { return profilePictureUrl; }
    public String getBio() { return bio; }
    public String getCity() { return city; }
    public String getCountry() { return country; }
    public String getRole() { return role; }
    public Boolean getIsActive() { return isActive; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
