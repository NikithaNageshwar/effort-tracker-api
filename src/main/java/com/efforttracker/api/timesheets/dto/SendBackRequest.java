package com.efforttracker.api.timesheets.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendBackRequest(
        @NotBlank @Size(max = 1000) String comment
) {}
