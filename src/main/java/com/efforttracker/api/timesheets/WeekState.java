package com.efforttracker.api.timesheets;

// OPEN has no corresponding row in the weeks table - it's the implicit
// default for a (person, weekStart) nobody has submitted yet. Every other
// state does have a row.
public enum WeekState {
    OPEN,
    SUBMITTED,
    SENT_BACK,
    AGREED
}
