package com.efforttracker.api.common;

import java.time.LocalDate;

// The single definition of "which week does this date belong to" - used
// wherever a date needs to be mapped to its week for locking or reporting.
// Keeping this in one place matters: keying week data by anything computed
// differently in two places is exactly how a date could silently fall
// outside its real week.
public final class Weeks {

    private Weeks() {}

    public static LocalDate mondayOf(LocalDate date) {
        return date.minusDays(date.getDayOfWeek().getValue() - 1L);
    }
}
