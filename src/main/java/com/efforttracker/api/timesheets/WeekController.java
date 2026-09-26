package com.efforttracker.api.timesheets;

import com.efforttracker.api.security.AuthenticatedPerson;
import com.efforttracker.api.timesheets.dto.SendBackRequest;
import com.efforttracker.api.timesheets.dto.TeamWeekStatusResponse;
import com.efforttracker.api.timesheets.dto.WeekViewResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
public class WeekController {

    private final WeekService weekService;

    public WeekController(WeekService weekService) {
        this.weekService = weekService;
    }

    // A member submitting their own week - always self, no personId needed.
    @PostMapping("/api/weeks/{weekStart}/submit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void submit(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        weekService.submit(principal.getId(), weekStart);
    }

    // Viewing a week's entries/totals/state - self, or that person's manager.
    @GetMapping("/api/people/{personId}/weeks/{weekStart}")
    public WeekViewResponse view(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @PathVariable Long personId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return weekService.getWeekView(principal.getId(), personId, weekStart);
    }

    @PostMapping("/api/people/{personId}/weeks/{weekStart}/agree")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void agree(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @PathVariable Long personId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        weekService.agree(principal.getId(), personId, weekStart);
    }

    @PostMapping("/api/people/{personId}/weeks/{weekStart}/send-back")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendBack(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @PathVariable Long personId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            @Valid @RequestBody SendBackRequest request) {
        weekService.sendBack(principal.getId(), personId, weekStart, request.comment());
    }

    // A manager's view of who on their team has/hasn't submitted.
    @GetMapping("/api/teams/{teamId}/weeks")
    public List<TeamWeekStatusResponse> teamStatus(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @PathVariable Long teamId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return weekService.teamStatus(principal.getId(), teamId, weekStart);
    }
}
