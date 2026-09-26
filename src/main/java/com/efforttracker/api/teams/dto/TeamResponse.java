package com.efforttracker.api.teams.dto;

import java.util.List;

public record TeamResponse(
        Long id,
        String name,
        Long managerPersonId,
        String managerFullName,
        List<MemberSummary> members
) {
    public record MemberSummary(Long personId, String fullName) {}
}
