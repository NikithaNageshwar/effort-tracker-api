package com.efforttracker.api.projects;

import com.efforttracker.api.projects.dto.TaskCreateRequest;
import com.efforttracker.api.projects.dto.TaskResponse;
import com.efforttracker.api.projects.dto.TaskUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public List<TaskResponse> list(@PathVariable Long projectId) {
        return taskService.list(projectId);
    }

    @GetMapping("/{taskId}")
    public TaskResponse get(@PathVariable Long projectId, @PathVariable Long taskId) {
        return taskService.getById(projectId, taskId);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(@PathVariable Long projectId, @Valid @RequestBody TaskCreateRequest request) {
        return taskService.create(projectId, request);
    }

    @PatchMapping("/{taskId}")
    @PreAuthorize("hasRole('ADMIN')")
    public TaskResponse update(
            @PathVariable Long projectId, @PathVariable Long taskId, @Valid @RequestBody TaskUpdateRequest request) {
        return taskService.update(projectId, taskId, request);
    }
}
