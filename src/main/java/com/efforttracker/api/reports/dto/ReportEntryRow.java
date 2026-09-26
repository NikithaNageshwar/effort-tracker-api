package com.efforttracker.api.reports.dto;

import com.efforttracker.api.timesheets.WorkState;

import java.math.BigDecimal;
import java.time.LocalDate;

// One row of detail behind a report - what an Excel/PDF export actually
// lists, alongside the totals in ReportResponse.
public record ReportEntryRow(
        LocalDate entryDate,
        String personFullName,
        String projectName,
        String taskName,
        BigDecimal hours,
        String description,
        WorkState workState
) {}
