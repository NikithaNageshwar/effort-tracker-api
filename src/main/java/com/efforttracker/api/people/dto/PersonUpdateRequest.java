package com.efforttracker.api.people.dto;

import com.efforttracker.api.people.PersonRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PersonUpdateRequest(
        @NotBlank @Size(max = 200) String fullName,
        @NotNull PersonRole role,
        boolean active
) {}
