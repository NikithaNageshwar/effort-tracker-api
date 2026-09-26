package com.efforttracker.api.people;

// "Manager" is deliberately not a value here. Whether someone manages a team
// is decided by Team.managerId pointing at them (added in stage 2), not by a
// role flag on Person - that keeps the two in sync automatically instead of
// needing an admin to remember to update both when a manager changes.
public enum PersonRole {
    ADMIN,
    MEMBER
}
