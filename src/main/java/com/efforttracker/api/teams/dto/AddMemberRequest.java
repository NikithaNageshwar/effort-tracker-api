package com.efforttracker.api.teams.dto;

import jakarta.validation.constraints.NotNull;

public record AddMemberRequest(
        @NotNull Long personId
) {}
