package com.efforttracker.api.timesheets.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record DuplicateTimeEntryRequest(
        @NotNull LocalDate entryDate
) {}
