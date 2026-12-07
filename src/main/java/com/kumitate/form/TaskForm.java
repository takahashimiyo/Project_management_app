package com.kumitate.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class TaskForm {
    @NotNull(message="プロジェクトを選択してください。") private Long projectId;
    @NotBlank(message="タスク名を入力してください。") private String name;
    @NotNull(message="担当者を選択してください。") private Long assigneeId;
    @NotNull(message="開始日を入力してください。") @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate startDate;
    @NotNull(message="納期を入力してください。") @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate dueDate;
    @NotBlank(message="ステータスを選択してください。") private String status;
    @NotBlank(message="優先度を選択してください。") private String priority;
    private String description;
    public Long getProjectId(){return projectId;} public void setProjectId(Long v){projectId=v;}
    public String getName(){return name;} public void setName(String v){name=v;}
    public Long getAssigneeId(){return assigneeId;} public void setAssigneeId(Long v){assigneeId=v;}
    public LocalDate getStartDate(){return startDate;} public void setStartDate(LocalDate v){startDate=v;}
    public LocalDate getDueDate(){return dueDate;} public void setDueDate(LocalDate v){dueDate=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public String getPriority(){return priority;} public void setPriority(String v){priority=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
}
