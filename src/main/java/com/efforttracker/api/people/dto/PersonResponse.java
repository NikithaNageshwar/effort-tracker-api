package com.efforttracker.api.people.dto;

import com.efforttracker.api.people.PersonRole;

public record PersonResponse(
        Long id,
        String fullName,
        String email,
        PersonRole role,
        boolean active,
        Long teamId
) {}
