package com.efforttracker.api.timesheets;

import com.efforttracker.api.common.exception.ConflictException;
import com.efforttracker.api.common.exception.ForbiddenException;
import com.efforttracker.api.common.exception.NotFoundException;
import com.efforttracker.api.common.exception.ValidationException;
import com.efforttracker.api.people.Person;
import com.efforttracker.api.people.PersonRepository;
import com.efforttracker.api.teams.Team;
import com.efforttracker.api.teams.TeamRepository;
import com.efforttracker.api.timesheets.dto.DayView;
import com.efforttracker.api.timesheets.dto.TeamWeekStatusResponse;
import com.efforttracker.api.timesheets.dto.TimeEntryResponse;
import com.efforttracker.api.timesheets.dto.WeekViewResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class WeekService {

    private final WeekRepository weekRepository;
    private final PersonRepository personRepository;
    private final TeamRepository teamRepository;
    private final TimeEntryRepository timeEntryRepository;

    public WeekService(
            WeekRepository weekRepository,
            PersonRepository personRepository,
            TeamRepository teamRepository,
            TimeEntryRepository timeEntryRepository) {
        this.weekRepository = weekRepository;
        this.personRepository = personRepository;
        this.teamRepository = teamRepository;
        this.timeEntryRepository = timeEntryRepository;
    }

    @Transactional(readOnly = true)
    public WeekViewResponse getWeekView(Long requesterId, Long targetPersonId, LocalDate weekStart) {
        requireMonday(weekStart);
        Person target = getPersonOrThrow(targetPersonId);
        if (!requesterId.equals(targetPersonId)) {
            requireIsManagerOf(requesterId, target);
        }

        LocalDate weekEnd = weekStart.plusDays(6);
        List<TimeEntry> entries = timeEntryRepository
                .findByPersonIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(targetPersonId, weekStart, weekEnd);
        Map<LocalDate, List<TimeEntry>> byDate = entries.stream()
                .collect(Collectors.groupingBy(TimeEntry::getEntryDate));

        List<DayView> days = weekStart.datesUntil(weekEnd.plusDays(1))
                .map(date -> {
                    List<TimeEntry> dayEntries = byDate.getOrDefault(date, List.of());
                    BigDecimal dayTotal = dayEntries.stream()
                            .map(TimeEntry::getHours)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new DayView(date, dayEntries.stream().map(this::toResponse).toList(), dayTotal);
                })
                .toList();

        BigDecimal weekTotal = days.stream().map(DayView::totalHours).reduce(BigDecimal.ZERO, BigDecimal::add);

        Week week = weekRepository.findByPersonIdAndWeekStart(targetPersonId, weekStart).orElse(null);
        WeekState state = week == null ? WeekState.OPEN : week.getState();
        String comment = week == null ? null : week.getComment();

        return new WeekViewResponse(weekStart, weekEnd, days, weekTotal, state, comment);
    }

    @Transactional
    public void submit(Long personId, LocalDate weekStart) {
        requireMonday(weekStart);
        Week week = weekRepository.findByPersonIdAndWeekStart(personId, weekStart).orElse(null);

        if (week != null && (week.getState() == WeekState.SUBMITTED || week.getState() == WeekState.AGREED)) {
            throw new ConflictException("This week is already " + week.getState().name().toLowerCase());
        }

        if (week == null) {
            week = new Week();
            week.setPerson(personRepository.getReferenceById(personId));
            week.setWeekStart(weekStart);
        }
        week.setState(WeekState.SUBMITTED);
        week.setSubmittedAt(Instant.now());
        // No longer relevant once resubmitted - it described what was wrong
        // with the previous submission.
        week.setComment(null);
        weekRepository.save(week);
    }

    @Transactional
    public void agree(Long managerId, Long targetPersonId, LocalDate weekStart) {
        Week week = decisionPrecheck(managerId, targetPersonId, weekStart);
        week.setState(WeekState.AGREED);
        week.setDecidedAt(Instant.now());
        week.setDecidedBy(personRepository.getReferenceById(managerId));
    }

    @Transactional
    public void sendBack(Long managerId, Long targetPersonId, LocalDate weekStart, String comment) {
        Week week = decisionPrecheck(managerId, targetPersonId, weekStart);
        week.setState(WeekState.SENT_BACK);
        week.setComment(comment);
        week.setDecidedAt(Instant.now());
        week.setDecidedBy(personRepository.getReferenceById(managerId));
    }

    @Transactional(readOnly = true)
    public List<TeamWeekStatusResponse> teamStatus(Long managerId, Long teamId, LocalDate weekStart) {
        requireMonday(weekStart);
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("Team " + teamId + " not found"));
        if (!team.getManager().getId().equals(managerId)) {
            throw new ForbiddenException("You do not manage this team");
        }

        List<Person> members = personRepository.findByTeamId(teamId);
        List<Long> memberIds = members.stream().map(Person::getId).toList();
        Map<Long, Week> weekByPersonId = weekRepository.findByPersonIdInAndWeekStart(memberIds, weekStart).stream()
                .collect(Collectors.toMap(w -> w.getPerson().getId(), w -> w));

        return members.stream()
                .map(member -> {
                    Week week = weekByPersonId.get(member.getId());
                    WeekState state = week == null ? WeekState.OPEN : week.getState();
                    Instant submittedAt = week == null ? null : week.getSubmittedAt();
                    return new TeamWeekStatusResponse(member.getId(), member.getFullName(), state, submittedAt);
                })
                .toList();
    }

    // Guard called by TimeEntryService before any create/update/delete -
    // the week an entry's date falls in must be OPEN or SENT_BACK.
    @Transactional(readOnly = true)
    public void assertEditable(Long personId, LocalDate entryDate) {
        LocalDate weekStart = mondayOf(entryDate);
        Week week = weekRepository.findByPersonIdAndWeekStart(personId, weekStart).orElse(null);
        if (week != null && (week.getState() == WeekState.SUBMITTED || week.getState() == WeekState.AGREED)) {
            throw new ConflictException(
                    "The week of " + weekStart + " is " + week.getState().name().toLowerCase()
                            + " and can no longer be changed");
        }
    }

    private Week decisionPrecheck(Long managerId, Long targetPersonId, LocalDate weekStart) {
        requireMonday(weekStart);
        Person target = getPersonOrThrow(targetPersonId);
        requireIsManagerOf(managerId, target);

        Week week = weekRepository.findByPersonIdAndWeekStart(targetPersonId, weekStart)
                .orElseThrow(() -> new ConflictException("This week has not been submitted"));
        if (week.getState() != WeekState.SUBMITTED) {
            throw new ConflictException("Only a submitted week can be reviewed (currently "
                    + week.getState().name().toLowerCase() + ")");
        }
        return week;
    }

    private void requireIsManagerOf(Long managerId, Person target) {
        Team team = target.getTeam();
        if (team == null || !team.getManager().getId().equals(managerId)) {
            throw new ForbiddenException("You are not this person's manager");
        }
    }

    private Person getPersonOrThrow(Long id) {
        return personRepository.findById(id).orElseThrow(() -> new NotFoundException("Person " + id + " not found"));
    }

    private void requireMonday(LocalDate weekStart) {
        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new ValidationException("weekStart must be a Monday");
        }
    }

    private LocalDate mondayOf(LocalDate date) {
        return date.minusDays(date.getDayOfWeek().getValue() - 1L);
    }

    private TimeEntryResponse toResponse(TimeEntry entry) {
        return new TimeEntryResponse(
                entry.getId(),
                entry.getEntryDate(),
                entry.getProject().getId(),
                entry.getProject().getName(),
                entry.getTask().getId(),
                entry.getTask().getName(),
                entry.getHours(),
                entry.getDescription(),
                entry.getWorkState());
    }
}
