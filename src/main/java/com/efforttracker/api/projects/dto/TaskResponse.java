package com.efforttracker.api.projects.dto;

public record TaskResponse(
        Long id,
        Long projectId,
        String name,
        boolean active
) {}
