package com.efforttracker.api.projects;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByProjectId(Long projectId);
    boolean existsByProjectIdAndNameIgnoreCase(Long projectId, String name);
}
