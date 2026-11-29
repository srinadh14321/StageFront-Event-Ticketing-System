package com.stagefront.authservice.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresIn,
        String email,
        String name,
        String role
) {
}
