package com.kumitate.service;

import com.kumitate.form.ProjectForm;
import com.kumitate.mapper.ProjectMapper;
import com.kumitate.mapper.UserMapper;
import com.kumitate.mapper.TaskMapper;
import com.kumitate.model.Project;
import com.kumitate.model.Task;
import com.kumitate.model.User;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectService {
    private final ProjectMapper projects;
    private final UserMapper users;
    private final TaskMapper tasks;
    public ProjectService(ProjectMapper projects, UserMapper users, TaskMapper tasks){this.projects=projects;this.users=users;this.tasks=tasks;}
    public List<Project> all(){return projects.findAll();}
    public Project get(Long id){Project project=projects.findById(id); if(project==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "対象データが見つかりません。"); return project;}
    public List<User> managers(){return users.findAll();}
    public User manager(Long id){return users.findById(id);}
    public List<Task> allTasks(){return tasks.findAll();}
    public List<Task> tasks(Long id){return tasks.findByProjectId(id);}
    public static long progress(List<Task> tasks){return tasks.isEmpty() ? 0 : Math.round(100.0 * tasks.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count() / tasks.size());}
    @Transactional
    public Long create(ProjectForm form, Long actorId){
        Project p=new Project(); p.setName(form.getName()); p.setClientName(form.getClientName()); p.setManagerId(form.getManagerId());
        p.setStartDate(form.getStartDate()); p.setDueDate(form.getDueDate()); p.setStatus(form.getStatus()); p.setDescription(form.getDescription());
        p.setCreatedBy(actorId); p.setUpdatedBy(actorId); projects.insert(p); return p.getId();
    }
}
