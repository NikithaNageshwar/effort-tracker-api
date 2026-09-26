package com.efforttracker.api.reports;

import com.efforttracker.api.common.Weeks;
import com.efforttracker.api.common.exception.ForbiddenException;
import com.efforttracker.api.common.exception.NotFoundException;
import com.efforttracker.api.common.exception.ValidationException;
import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRepository;
import com.efforttracker.api.reports.dto.ReportEntryRow;
import com.efforttracker.api.reports.dto.ReportResponse;
import com.efforttracker.api.teams.Team;
import com.efforttracker.api.teams.TeamRepository;
import com.efforttracker.api.timesheets.TimeEntry;
import com.efforttracker.api.timesheets.TimeEntryRepository;
import com.efforttracker.api.timesheets.Week;
import com.efforttracker.api.timesheets.WeekRepository;
import com.efforttracker.api.timesheets.WeekState;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final TimeEntryRepository timeEntryRepository;
    private final WeekRepository weekRepository;
    private final PersonRepository personRepository;
    private final TeamRepository teamRepository;

    public ReportService(
            TimeEntryRepository timeEntryRepository,
            WeekRepository weekRepository,
            PersonRepository personRepository,
            TeamRepository teamRepository) {
        this.timeEntryRepository = timeEntryRepository;
        this.weekRepository = weekRepository;
        this.personRepository = personRepository;
        this.teamRepository = teamRepository;
    }

    @Transactional(readOnly = true)
    public ReportResponse generate(
            Long callerId, Long personId, Long teamId, Long projectId, WeekState weekState, LocalDate from, LocalDate to) {
        return aggregate(from, to, resolveEntries(callerId, personId, teamId, projectId, weekState, from, to));
    }

    // Same filters, same authorization, as both the totals (for the
    // "Summary" sheet/section) and the raw rows behind them (for the
    // "Entries" sheet/section) - what ExportService turns into a file. One
    // query, not two, unlike calling generate() and a separate rows method.
    @Transactional(readOnly = true)
    public ReportBundle generateBundle(
            Long callerId, Long personId, Long teamId, Long projectId, WeekState weekState, LocalDate from, LocalDate to) {
        List<TimeEntry> entries = resolveEntries(callerId, personId, teamId, projectId, weekState, from, to);
        ReportResponse summary = aggregate(from, to, entries);
        List<ReportEntryRow> rows = entries.stream()
                .map(e -> new ReportEntryRow(
                        e.getEntryDate(),
                        e.getPerson().getFullName(),
                        e.getProject().getName(),
                        e.getTask().getName(),
                        e.getHours(),
                        e.getDescription(),
                        e.getWorkState()))
                .toList();
        return new ReportBundle(summary, rows);
    }

    public record ReportBundle(ReportResponse summary, List<ReportEntryRow> rows) {}

    private List<TimeEntry> resolveEntries(
            Long callerId, Long personId, Long teamId, Long projectId, WeekState weekState, LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new ValidationException("'to' must not be before 'from'");
        }

        List<Long> personIds = resolveScope(callerId, personId, teamId);
        List<TimeEntry> entries = timeEntryRepository.findForReport(personIds, from, to, projectId);
        if (weekState != null) {
            entries = filterByWeekState(entries, weekState);
        }
        return entries;
    }

    // A manager only ever reports on their own team - not a personId or
    // teamId belonging to someone else's. Self-reporting always allowed.
    private List<Long> resolveScope(Long callerId, Long personId, Long teamId) {
        if (personId != null) {
            if (personId.equals(callerId)) {
                return List.of(personId);
            }
            Person target = personRepository.findById(personId)
                    .orElseThrow(() -> new NotFoundException("Person " + personId + " not found"));
            requireManagerOf(callerId, target);
            return List.of(personId);
        }

        if (teamId != null) {
            Team team = teamRepository.findById(teamId)
                    .orElseThrow(() -> new NotFoundException("Team " + teamId + " not found"));
            if (!team.getManager().getId().equals(callerId)) {
                throw new ForbiddenException("You do not manage this team");
            }
            return personRepository.findByTeamId(teamId).stream().map(Person::getId).toList();
        }

        return List.of(callerId);
    }

    private void requireManagerOf(Long managerId, Person target) {
        Team team = target.getTeam();
        if (team == null || !team.getManager().getId().equals(managerId)) {
            throw new ForbiddenException("You are not this person's manager");
        }
    }

    private List<TimeEntry> filterByWeekState(List<TimeEntry> entries, WeekState filterState) {
        record Key(Long personId, LocalDate weekStart) {}

        List<Long> personIds = entries.stream().map(e -> e.getPerson().getId()).distinct().toList();
        List<LocalDate> weekStarts = entries.stream()
                .map(e -> Weeks.mondayOf(e.getEntryDate())).distinct().toList();
        if (personIds.isEmpty()) {
            return entries;
        }

        Map<Key, WeekState> stateByKey = weekRepository.findByPersonIdInAndWeekStartIn(personIds, weekStarts).stream()
                .collect(Collectors.toMap(
                        w -> new Key(w.getPerson().getId(), w.getWeekStart()), Week::getState));

        return entries.stream()
                .filter(e -> {
                    Key key = new Key(e.getPerson().getId(), Weeks.mondayOf(e.getEntryDate()));
                    WeekState state = stateByKey.getOrDefault(key, WeekState.OPEN);
                    return state == filterState;
                })
                .toList();
    }

    private ReportResponse aggregate(LocalDate from, LocalDate to, List<TimeEntry> entries) {
        BigDecimal total = sum(entries);

        List<ReportResponse.PersonTotal> byPerson = entries.stream()
                .collect(Collectors.groupingBy(e -> e.getPerson().getId()))
                .entrySet().stream()
                .map(entry -> {
                    List<TimeEntry> forPerson = entry.getValue();
                    return new ReportResponse.PersonTotal(
                            entry.getKey(), forPerson.get(0).getPerson().getFullName(), sum(forPerson));
                })
                .sorted(Comparator.comparing(ReportResponse.PersonTotal::fullName))
                .toList();

        List<ReportResponse.ProjectTotal> byProject = entries.stream()
                .collect(Collectors.groupingBy(e -> e.getProject().getId()))
                .entrySet().stream()
                .map(entry -> {
                    List<TimeEntry> forProject = entry.getValue();
                    return new ReportResponse.ProjectTotal(
                            entry.getKey(), forProject.get(0).getProject().getName(), sum(forProject));
                })
                .sorted(Comparator.comparing(ReportResponse.ProjectTotal::projectName))
                .toList();

        List<ReportResponse.WeekTotal> byWeek = entries.stream()
                .collect(Collectors.groupingBy(e -> Weeks.mondayOf(e.getEntryDate())))
                .entrySet().stream()
                .map(entry -> new ReportResponse.WeekTotal(entry.getKey(), sum(entry.getValue())))
                .sorted(Comparator.comparing(ReportResponse.WeekTotal::weekStart))
                .toList();

        return new ReportResponse(from, to, total, byPerson, byProject, byWeek);
    }

    private BigDecimal sum(List<TimeEntry> entries) {
        return entries.stream().map(TimeEntry::getHours).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
