package com.kumitate.service;

import com.kumitate.form.TaskForm;
import com.kumitate.mapper.ProjectMapper;
import com.kumitate.mapper.TaskMapper;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.Project;
import com.kumitate.model.Task;
import com.kumitate.model.User;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TaskService {
    private final TaskMapper tasks; private final ProjectMapper projects; private final UserMapper users;
    public TaskService(TaskMapper tasks, ProjectMapper projects, UserMapper users){this.tasks=tasks;this.projects=projects;this.users=users;}
    public List<Task> all(){return tasks.findAll();}
    public List<Project> projects(){return projects.findAll();}
    public List<User> users(){return users.findAll();}
    public User user(Long id){return users.findById(id);}
    public Project project(Long id){return projects.findById(id);}
    public Task get(Long id){Task t=tasks.findById(id);if(t==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"対象データが見つかりません。");return t;}
    public static class RuleViolation extends RuntimeException { public RuleViolation(String message){super(message);} }
    @Transactional
    public Long create(TaskForm f, Long actorId){
        // Project updates and deletes acquire the same row lock before checking tasks.
        Project p=projects.findByIdForUpdate(f.getProjectId());
        if(p==null) throw new RuleViolation("登録済みのプロジェクトを選択してください。");
        if("COMPLETED".equals(p.getStatus())) throw new RuleViolation("プロジェクトが完了しているため変更できません。");
        if(f.getStartDate().isBefore(p.getStartDate()) || f.getDueDate().isAfter(p.getDueDate())) throw new RuleViolation("プロジェクトの期間内の日付を指定してください。");
        if(users.findById(f.getAssigneeId())==null) throw new RuleViolation("登録済みの担当者を選択してください。");
        Task t=new Task();t.setProjectId(f.getProjectId());t.setName(f.getName());t.setAssigneeId(f.getAssigneeId());t.setStartDate(f.getStartDate());t.setDueDate(f.getDueDate());t.setStatus(f.getStatus());t.setDescription(f.getDescription());t.setCreatedBy(actorId);t.setUpdatedBy(actorId);tasks.insert(t);return t.getId();
    }
}
