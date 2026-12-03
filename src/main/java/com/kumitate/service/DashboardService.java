package com.kumitate.service;

import com.kumitate.dto.DashboardData;
import com.kumitate.mapper.DashboardMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Autowired;
import com.kumitate.mapper.ProjectMapper;
import com.kumitate.mapper.TaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private final ProjectMapper projects;
    private final TaskMapper tasks;
    private final DashboardMapper dashboard;
    private final Clock clock;

    @Autowired
    public DashboardService(ProjectMapper projects, TaskMapper tasks, DashboardMapper dashboard) {
        this(projects, tasks, dashboard, Clock.systemUTC());
    }
    DashboardService(ProjectMapper projects, TaskMapper tasks, DashboardMapper dashboard, Clock clock) {
        this.projects=projects; this.tasks=tasks; this.dashboard=dashboard; this.clock=clock;
    }

    @Transactional(readOnly = true)
    public DashboardData getDashboard(Long userId, String due, String assignee) {
        LocalDate date = LocalDate.now(clock.withZone(ZoneId.of("Asia/Tokyo")));
        var users = dashboard.userOptions();
        Long selected = null;
        if ("me".equals(assignee)) selected = userId;
        else if (!"all".equals(assignee)) {
            try { selected = Long.valueOf(assignee); } catch (NumberFormatException e) { throw new IllegalArgumentException("担当者が不正です"); }
            Long id = selected;
            if (id <= 0 || users.stream().noneMatch(u -> u.id().equals(id))) throw new IllegalArgumentException("担当者が存在しません");
        }
        var summary = dashboard.countDue(date, date.plusDays(7), null);
        var counts = selected == null ? summary : dashboard.countDue(date, date.plusDays(7), selected);
        return new DashboardData(date, projects.countByStatus(), tasks.countByStatus(), summary, counts,
            dashboard.dueTasks(date,date.plusDays(7),selected,due), dashboard.countMine(userId), dashboard.myTasks(userId),
            dashboard.projectRows(), users, due, assignee);
    }
}
