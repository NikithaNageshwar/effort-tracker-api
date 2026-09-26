package com.efforttracker.api.security.dto;

public record LoginResponse(
        String token,
        Long personId,
        String fullName,
        String email,
        String role
) {}
