package com.efforttracker.api.timesheets.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DayView(
        LocalDate date,
        List<TimeEntryResponse> entries,
        BigDecimal totalHours
) {}
