package com.efforttracker.api.timesheets;

import com.efforttracker.api.security.AuthenticatedPerson;
import com.efforttracker.api.timesheets.dto.DuplicateTimeEntryRequest;
import com.efforttracker.api.timesheets.dto.TimeEntryRequest;
import com.efforttracker.api.timesheets.dto.TimeEntryResponse;
import com.efforttracker.api.timesheets.dto.WeekViewResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/time-entries")
public class TimeEntryController {

    private final TimeEntryService timeEntryService;
    private final WeekService weekService;

    public TimeEntryController(TimeEntryService timeEntryService, WeekService weekService) {
        this.timeEntryService = timeEntryService;
        this.weekService = weekService;
    }

    // Arbitrary date range, not just one week - "a member looks back over
    // their own history ... across any stretch of dates they choose."
    // Always self; a manager reviewing someone else's week uses the
    // per-person week endpoints instead.
    @GetMapping
    public List<TimeEntryResponse> history(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return timeEntryService.history(principal.getId(), from, to);
    }

    @GetMapping("/week")
    public WeekViewResponse week(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return weekService.getWeekView(principal.getId(), principal.getId(), weekStart);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TimeEntryResponse create(
            @AuthenticationPrincipal AuthenticatedPerson principal, @Valid @RequestBody TimeEntryRequest request) {
        return timeEntryService.create(principal.getId(), request);
    }

    @PutMapping("/{id}")
    public TimeEntryResponse update(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @PathVariable Long id,
            @Valid @RequestBody TimeEntryRequest request) {
        return timeEntryService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedPerson principal, @PathVariable Long id) {
        timeEntryService.delete(principal.getId(), id);
    }

    @PostMapping("/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeEntryResponse duplicate(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @PathVariable Long id,
            @Valid @RequestBody DuplicateTimeEntryRequest request) {
        return timeEntryService.duplicate(principal.getId(), id, request);
    }
}
