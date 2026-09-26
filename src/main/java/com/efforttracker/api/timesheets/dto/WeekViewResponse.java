package com.efforttracker.api.timesheets.dto;

import com.efforttracker.api.timesheets.WeekState;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record WeekViewResponse(
        LocalDate weekStart,
        LocalDate weekEnd,
        List<DayView> days,
        BigDecimal totalHours,
        WeekState state,
        String comment
) {}
