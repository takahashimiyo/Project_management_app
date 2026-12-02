package com.kumitate.service;

import com.kumitate.dto.StatusCounts;
import com.kumitate.mapper.ProjectMapper;
import com.kumitate.mapper.TaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private final ProjectMapper projects;
    private final TaskMapper tasks;

    public DashboardService(ProjectMapper projects, TaskMapper tasks) {
        this.projects = projects;
        this.tasks = tasks;
    }

    public record Dashboard(StatusCounts projects, StatusCounts tasks) {}

    @Transactional(readOnly = true)
    public Dashboard getDashboard() {
        return new Dashboard(projects.countByStatus(), tasks.countByStatus());
    }
}
