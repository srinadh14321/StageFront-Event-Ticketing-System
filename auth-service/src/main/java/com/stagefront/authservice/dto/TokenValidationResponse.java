package com.stagefront.authservice.dto;

public record TokenValidationResponse(
        boolean valid,
        String email,
        String role
) {
}
