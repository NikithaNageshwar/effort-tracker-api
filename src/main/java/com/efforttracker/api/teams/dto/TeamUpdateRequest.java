package com.efforttracker.api.teams.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TeamUpdateRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull Long managerPersonId
) {}
