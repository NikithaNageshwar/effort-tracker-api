package com.efforttracker.api.projects.dto;

public record ProjectResponse(
        Long id,
        String name,
        boolean active
) {}
