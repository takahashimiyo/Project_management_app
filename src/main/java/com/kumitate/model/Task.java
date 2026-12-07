package com.kumitate.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Task {
    private Long id;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }

    private Long projectId;
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long value) { this.projectId = value; }

    private String name;
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }

    private Long assigneeId;
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long value) { this.assigneeId = value; }

    private LocalDate startDate;
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate value) { this.startDate = value; }

    private LocalDate dueDate;
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate value) { this.dueDate = value; }

    private String status;
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }

    private String priority;
    public String getPriority() { return priority; }
    public void setPriority(String value) { this.priority = value; }
    public String getPriorityLabel() { return priorityLabel(priority); }
    public static String priorityLabel(String value) { return "HIGH".equals(value) ? "高" : "LOW".equals(value) ? "低" : "中"; }

    private String description;
    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }

    private LocalDateTime completedAt;
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime value) { this.completedAt = value; }

    private LocalDateTime createdAt;
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }

    private LocalDateTime updatedAt;
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }

    private Long createdBy;
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long value) { this.createdBy = value; }

    private Long updatedBy;
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long value) { this.updatedBy = value; }

}
