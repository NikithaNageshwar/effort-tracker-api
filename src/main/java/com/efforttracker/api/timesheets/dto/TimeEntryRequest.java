package com.efforttracker.api.timesheets.dto;

import com.efforttracker.api.timesheets.WorkState;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TimeEntryRequest(
        @NotNull LocalDate entryDate,
        @NotNull Long projectId,
        @NotNull Long taskId,
        @NotNull @DecimalMin("0.25") @DecimalMax("24.00") BigDecimal hours,
        @NotBlank @Size(max = 1000) String description,
        @NotNull WorkState workState
) {}
