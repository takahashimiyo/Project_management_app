package com.kumitate.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class ProjectForm {
    @NotBlank(message="プロジェクト名を入力してください。") private String name;
    private String clientName;
    @NotNull(message="担当者を選択してください。") private Long managerId;
    @NotNull(message="開始日を入力してください。") @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate startDate;
    @NotNull(message="納期を入力してください。") @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate dueDate;
    @NotBlank(message="ステータスを選択してください。") private String status;
    private String description;
    public String getName(){return name;} public void setName(String value){name=value;}
    public String getClientName(){return clientName;} public void setClientName(String value){clientName=value;}
    public Long getManagerId(){return managerId;} public void setManagerId(Long value){managerId=value;}
    public LocalDate getStartDate(){return startDate;} public void setStartDate(LocalDate value){startDate=value;}
    public LocalDate getDueDate(){return dueDate;} public void setDueDate(LocalDate value){dueDate=value;}
    public String getStatus(){return status;} public void setStatus(String value){status=value;}
    public String getDescription(){return description;} public void setDescription(String value){description=value;}
}
