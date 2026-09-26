package com.efforttracker.api.timesheets.dto;

import com.efforttracker.api.timesheets.WeekState;

import java.time.Instant;

public record TeamWeekStatusResponse(
        Long personId,
        String fullName,
        WeekState state,
        Instant submittedAt
) {}
