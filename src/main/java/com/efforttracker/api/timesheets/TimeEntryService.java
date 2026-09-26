package com.efforttracker.api.timesheets;

import com.efforttracker.api.common.exception.NotFoundException;
import com.efforttracker.api.common.exception.ValidationException;
import com.efforttracker.api.people.PersonRepository;
import com.efforttracker.api.projects.Project;
import com.efforttracker.api.projects.ProjectService;
import com.efforttracker.api.projects.Task;
import com.efforttracker.api.projects.TaskService;
import com.efforttracker.api.timesheets.dto.DuplicateTimeEntryRequest;
import com.efforttracker.api.timesheets.dto.TimeEntryRequest;
import com.efforttracker.api.timesheets.dto.TimeEntryResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class TimeEntryService {

    private final TimeEntryRepository timeEntryRepository;
    private final PersonRepository personRepository;
    private final ProjectService projectService;
    private final TaskService taskService;
    private final WeekService weekService;

    public TimeEntryService(
            TimeEntryRepository timeEntryRepository,
            PersonRepository personRepository,
            ProjectService projectService,
            TaskService taskService,
            WeekService weekService) {
        this.timeEntryRepository = timeEntryRepository;
        this.personRepository = personRepository;
        this.projectService = projectService;
        this.taskService = taskService;
        this.weekService = weekService;
    }

    @Transactional
    public TimeEntryResponse create(Long personId, TimeEntryRequest request) {
        weekService.assertEditable(personId, request.entryDate());
        Project project = projectService.getActiveOrThrow(request.projectId());
        Task task = taskService.getActiveOrThrow(request.projectId(), request.taskId());

        TimeEntry entry = new TimeEntry();
        entry.setPerson(personRepository.getReferenceById(personId));
        entry.setProject(project);
        entry.setTask(task);
        entry.setEntryDate(request.entryDate());
        entry.setHours(request.hours());
        entry.setDescription(request.description());
        entry.setWorkState(request.workState());

        return toResponse(timeEntryRepository.save(entry));
    }

    @Transactional
    public TimeEntryResponse update(Long personId, Long id, TimeEntryRequest request) {
        TimeEntry entry = getOwnedOrThrow(personId, id);
        // Both the entry's current date and the (possibly different)
        // requested date must fall in an editable week - otherwise moving an
        // entry could smuggle it out of a locked week, or into one.
        weekService.assertEditable(personId, entry.getEntryDate());
        weekService.assertEditable(personId, request.entryDate());

        Project project = projectService.getActiveOrThrow(request.projectId());
        Task task = taskService.getActiveOrThrow(request.projectId(), request.taskId());

        entry.setProject(project);
        entry.setTask(task);
        entry.setEntryDate(request.entryDate());
        entry.setHours(request.hours());
        entry.setDescription(request.description());
        entry.setWorkState(request.workState());

        return toResponse(entry);
    }

    @Transactional
    public void delete(Long personId, Long id) {
        TimeEntry entry = getOwnedOrThrow(personId, id);
        weekService.assertEditable(personId, entry.getEntryDate());
        timeEntryRepository.delete(entry);
    }

    @Transactional
    public TimeEntryResponse duplicate(Long personId, Long id, DuplicateTimeEntryRequest request) {
        TimeEntry source = getOwnedOrThrow(personId, id);
        weekService.assertEditable(personId, request.entryDate());

        TimeEntry copy = new TimeEntry();
        copy.setPerson(personRepository.getReferenceById(personId));
        copy.setProject(source.getProject());
        copy.setTask(source.getTask());
        copy.setEntryDate(request.entryDate());
        copy.setHours(source.getHours());
        copy.setDescription(source.getDescription());
        copy.setWorkState(source.getWorkState());

        return toResponse(timeEntryRepository.save(copy));
    }

    @Transactional(readOnly = true)
    public List<TimeEntryResponse> history(Long personId, LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new ValidationException("'to' must not be before 'from'");
        }
        return timeEntryRepository
                .findByPersonIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(personId, from, to)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Looking up by (id, personId) together, rather than by id and then
    // checking ownership after, means someone else's entry comes back 404
    // instead of 403 - a non-owner never even learns the entry exists.
    private TimeEntry getOwnedOrThrow(Long personId, Long id) {
        return timeEntryRepository.findByIdAndPersonId(id, personId)
                .orElseThrow(() -> new NotFoundException("Time entry " + id + " not found"));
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
