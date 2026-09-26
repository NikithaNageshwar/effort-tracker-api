package com.efforttracker.api.projects;

import com.efforttracker.api.common.exception.ConflictException;
import com.efforttracker.api.common.exception.NotFoundException;
import com.efforttracker.api.projects.dto.ProjectCreateRequest;
import com.efforttracker.api.projects.dto.ProjectResponse;
import com.efforttracker.api.projects.dto.ProjectUpdateRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> list() {
        return projectRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse getById(Long id) {
        return toResponse(projectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Project " + id + " not found")));
    }

    @Transactional
    public ProjectResponse create(ProjectCreateRequest request) {
        if (projectRepository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException("A project named '" + request.name() + "' already exists");
        }
        Project project = new Project();
        project.setName(request.name());
        project.setActive(true);
        return toResponse(projectRepository.save(project));
    }

    @Transactional
    public ProjectResponse update(Long id, ProjectUpdateRequest request) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Project " + id + " not found"));

        if (!project.getName().equalsIgnoreCase(request.name())
                && projectRepository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException("A project named '" + request.name() + "' already exists");
        }

        project.setName(request.name());
        project.setActive(request.active());
        return toResponse(project);
    }

    // Used by TaskService and TimeEntryService to validate a project
    // reference before attaching anything to it - public because those live
    // in different domain packages.
    @Transactional(readOnly = true)
    public Project getActiveOrThrow(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Project " + id + " not found"));
        if (!project.isActive()) {
            throw new ConflictException("Project '" + project.getName() + "' is not active");
        }
        return project;
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(project.getId(), project.getName(), project.isActive());
    }
}
