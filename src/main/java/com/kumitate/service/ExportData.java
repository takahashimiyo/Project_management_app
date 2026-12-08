package com.kumitate.service;

import com.kumitate.dto.ListFilter;
import com.kumitate.model.Project;
import com.kumitate.model.Task;
import com.kumitate.model.User;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Typed, format-independent export rows. IDs are used only for joins. */
public final class ExportData {
    private ExportData() {}
    public record ProjectRow(String name, String client, String manager, LocalDate start, LocalDate due, String status, long progress) {}
    public record TaskRow(String name, String project, String assignee, LocalDate start, LocalDate due, String status, String priority) {}
    private static Map<Long, String> names(List<User> users) {
        return users.stream().collect(Collectors.toMap(User::getId, User::getName));
    }
    public static List<ProjectRow> projects(ProjectService service, ListFilter filter, Long actorId) {
        var projects = service.filtered(filter, actorId);
        var managers = names(service.managers());
        var tasks = service.allTasks().stream().collect(Collectors.groupingBy(Task::getProjectId));
        return projects.stream().map(p -> new ProjectRow(p.getName(), p.getClientName(), managers.get(p.getManagerId()),
            p.getStartDate(), p.getDueDate(), status(p.getStatus()), ProjectService.progress(tasks.getOrDefault(p.getId(), List.of())))).toList();
    }
    public static List<TaskRow> tasks(TaskService service, ListFilter filter, Long actorId) {
        var tasks = service.filtered(filter, actorId);
        var users = names(service.users());
        var projects = service.projects().stream().collect(Collectors.toMap(Project::getId, Project::getName));
        return tasks.stream().map(t -> new TaskRow(t.getName(), projects.get(t.getProjectId()), users.get(t.getAssigneeId()),
            t.getStartDate(), t.getDueDate(), status(t.getStatus()), Task.priorityLabel(t.getPriority()))).toList();
    }
    private static String status(String value) {
        return switch (value) { case "NOT_STARTED" -> "未着手"; case "IN_PROGRESS" -> "進行中"; case "COMPLETED" -> "完了"; default -> throw new IllegalStateException("Invalid status"); };
    }
}
