package com.efforttracker.api.projects;

import com.efforttracker.api.common.exception.ConflictException;
import com.efforttracker.api.common.exception.NotFoundException;
import com.efforttracker.api.projects.dto.TaskCreateRequest;
import com.efforttracker.api.projects.dto.TaskResponse;
import com.efforttracker.api.projects.dto.TaskUpdateRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectService projectService;

    public TaskService(TaskRepository taskRepository, ProjectService projectService) {
        this.taskRepository = taskRepository;
        this.projectService = projectService;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list(Long projectId) {
        projectService.getActiveOrThrow(projectId);
        return taskRepository.findByProjectId(projectId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getById(Long projectId, Long taskId) {
        return toResponse(findOnProjectOrThrow(projectId, taskId));
    }

    @Transactional
    public TaskResponse create(Long projectId, TaskCreateRequest request) {
        Project project = projectService.getActiveOrThrow(projectId);
        if (taskRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
            throw new ConflictException("A task named '" + request.name() + "' already exists on this project");
        }
        Task task = new Task();
        task.setProject(project);
        task.setName(request.name());
        task.setActive(true);
        return toResponse(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse update(Long projectId, Long taskId, TaskUpdateRequest request) {
        Task task = findOnProjectOrThrow(projectId, taskId);

        if (!task.getName().equalsIgnoreCase(request.name())
                && taskRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
            throw new ConflictException("A task named '" + request.name() + "' already exists on this project");
        }

        task.setName(request.name());
        task.setActive(request.active());
        return toResponse(task);
    }

    // Used by TimeEntryService to validate a task reference - public because
    // that service lives in a different domain package.
    @Transactional(readOnly = true)
    public Task getActiveOrThrow(Long projectId, Long taskId) {
        Task task = findOnProjectOrThrow(projectId, taskId);
        if (!task.isActive()) {
            throw new ConflictException("Task '" + task.getName() + "' is not active");
        }
        return task;
    }

    private Task findOnProjectOrThrow(Long projectId, Long taskId) {
        return taskRepository.findById(taskId)
                .filter(t -> t.getProject().getId().equals(projectId))
                .orElseThrow(() -> new NotFoundException("Task " + taskId + " not found on project " + projectId));
    }

    private TaskResponse toResponse(Task task) {
        return new TaskResponse(task.getId(), task.getProject().getId(), task.getName(), task.isActive());
    }
}
