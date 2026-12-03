package com.kumitate.dto;

import java.time.LocalDate;
import java.util.List;
import com.kumitate.service.ProjectService;

public record DashboardData(LocalDate date, StatusCounts projects, StatusCounts tasks, DueCounts summaryDue,
        DueCounts dueCounts, List<TaskRow> dueTasks, long myCount, List<TaskRow> myTasks,
        List<ProjectRow> projectRows, List<UserOption> users, String due, String assignee) {
    public String relativeDue(LocalDate dueDate) {
        long days = java.time.temporal.ChronoUnit.DAYS.between(date, dueDate);
        return days < 0 ? (-days) + "日超過" : days == 0 ? "本日納期" : "あと" + days + "日";
    }
    public record DueCounts(long all, long overdue, long today, long upcoming) {}
    public record UserOption(Long id, String name) {}
    public record TaskRow(Long id, String name, Long projectId, String projectName, Long assigneeId,
            String assigneeName, LocalDate dueDate, String status, String priority) {
        public String getPriorityLabel() { return "HIGH".equals(priority) ? "高" : "LOW".equals(priority) ? "低" : "中"; }
    }
    public record ProjectRow(Long id, String name, Long managerId, String managerName, LocalDate dueDate,
            String status, long totalTasks, long completedTasks) {
        public long getProgress() { return ProjectService.progress(completedTasks, totalTasks); }
        public boolean isNoTasks() { return totalTasks == 0; }
    }
}
