package com.kumitate.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Project {
    private Long id;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }

    private String name;
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }

    private String clientName;
    public String getClientName() { return clientName; }
    public void setClientName(String value) { this.clientName = value; }

    private Long managerId;
    public Long getManagerId() { return managerId; }
    public void setManagerId(Long value) { this.managerId = value; }

    private LocalDate startDate;
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate value) { this.startDate = value; }

    private LocalDate dueDate;
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate value) { this.dueDate = value; }

    private String status;
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }

    private String description;
    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }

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
