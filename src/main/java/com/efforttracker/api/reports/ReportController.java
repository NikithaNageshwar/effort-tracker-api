package com.efforttracker.api.reports;

import com.efforttracker.api.reports.dto.ReportResponse;
import com.efforttracker.api.security.AuthenticatedPerson;
import com.efforttracker.api.timesheets.WeekState;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    // Exactly one of personId/teamId narrows whose data this covers -
    // omitting both defaults to the caller's own history. See
    // ReportService.resolveScope for the authorization rules.
    @GetMapping("/api/reports")
    public ReportResponse report(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @RequestParam(required = false) Long personId,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) WeekState weekState,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.generate(principal.getId(), personId, teamId, projectId, weekState, from, to);
    }
}
