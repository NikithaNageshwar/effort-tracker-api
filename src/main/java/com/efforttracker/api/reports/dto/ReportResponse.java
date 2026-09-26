package com.efforttracker.api.reports.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReportResponse(
        LocalDate from,
        LocalDate to,
        BigDecimal totalHours,
        List<PersonTotal> byPerson,
        List<ProjectTotal> byProject,
        List<WeekTotal> byWeek
) {
    public record PersonTotal(Long personId, String fullName, BigDecimal totalHours) {}

    public record ProjectTotal(Long projectId, String projectName, BigDecimal totalHours) {}

    public record WeekTotal(LocalDate weekStart, BigDecimal totalHours) {}
}
