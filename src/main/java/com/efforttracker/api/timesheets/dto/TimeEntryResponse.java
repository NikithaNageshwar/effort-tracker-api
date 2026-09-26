package com.efforttracker.api.timesheets.dto;

import com.efforttracker.api.timesheets.WorkState;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TimeEntryResponse(
        Long id,
        LocalDate entryDate,
        Long projectId,
        String projectName,
        Long taskId,
        String taskName,
        BigDecimal hours,
        String description,
        WorkState workState
) {}
