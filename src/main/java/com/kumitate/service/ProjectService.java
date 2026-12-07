package com.kumitate.service;

import com.kumitate.form.ProjectForm;
import com.kumitate.mapper.ProjectMapper;
import com.kumitate.mapper.UserMapper;
import com.kumitate.mapper.TaskMapper;
import com.kumitate.model.Project;
import com.kumitate.model.Task;
import com.kumitate.model.User;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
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
    public List<Project> filtered(com.kumitate.dto.ListFilter filter){return projects.findFiltered(filter.completion(),filter.status());}
    public List<Project> filtered(com.kumitate.dto.ListFilter filter, Long actorId){
        Long managerId = null;
        if ("me".equals(filter.manager())) managerId = actorId;
        else if (filter.manager() != null) {
            managerId = Long.valueOf(filter.manager());
            if (users.findById(managerId) == null) throw new IllegalArgumentException("指定された担当者が見つかりません。担当者を選択し直してください。");
        }
        return projects.findWithConditions(filter.completion(), filter.status(), filter.client(), managerId);
    }
    public record ClientOption(String value, String label, boolean selected) {}
    public record ManagerOption(Long id, String label) {}
    public List<ClientOption> clientOptions(String selected) {
        String representative = selected == null ? null : projects.findClientRepresentative(selected);
        List<ClientOption> options = new ArrayList<>();
        for (String name : projects.findClientNames()) {
            if (com.kumitate.dto.ListFilter.validClient(name)) options.add(new ClientOption(name, clientLabel(name), name.equals(representative)));
        }
        if (selected != null && representative == null) options.add(new ClientOption(selected, clientLabel(selected), true));
        return options;
    }
    private static String clientLabel(String name) {
        int start = name.length();
        while (start > 0 && (name.charAt(start - 1) == ' ' || name.charAt(start - 1) == '　')) start--;
        if (start == name.length()) return name;
        StringBuilder spaces = new StringBuilder();
        for (int i = start; i < name.length(); i++) spaces.append(name.charAt(i) == ' ' ? "半" : "全");
        return name.substring(0, start) + "（末尾空白：" + spaces + "）";
    }
    public static List<ManagerOption> managerOptions(List<User> source) {
        List<User> ordered = source.stream().sorted(Comparator.comparing(User::getId)).toList();
        Map<String, Long> totals = ordered.stream().collect(java.util.stream.Collectors.groupingBy(User::getName, java.util.stream.Collectors.counting()));
        Map<String, Integer> numbers = new HashMap<>();
        return ordered.stream().map(u -> new ManagerOption(u.getId(), totals.get(u.getName()) > 1
                ? u.getName() + "（" + numbers.merge(u.getName(), 1, Integer::sum) + "）" : u.getName())).toList();
    }
    public long total(){return projects.countByStatus().total();}
    public Project get(Long id){Project project=projects.findById(id); if(project==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "対象データが見つかりません。"); return project;}
    public List<User> managers(){return users.findAll();}
    public User manager(Long id){return users.findById(id);}
    public List<Task> allTasks(){return tasks.findAll();}
    public List<Task> tasks(Long id){return tasks.findByProjectId(id);}
    public static long progress(long completed, long total){return total == 0 ? 0 : Math.round(100.0 * completed / total);}
    public static long progress(List<Task> tasks){return progress(tasks.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count(), tasks.size());}
    public static class RuleViolation extends RuntimeException {
        public RuleViolation(String message) { super(message); }
    }
    private Project lock(Long id) {
        Project p=projects.findByIdForUpdate(id);
        if(p==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "対象のプロジェクトが見つかりません。");
        return p;
    }
    @Transactional
    public void update(Long id, ProjectForm form, Long actorId) {
        Project p=lock(id);
        var related=tasks.findByProjectId(id);
        if(related.stream().anyMatch(t -> t.getStartDate().isBefore(form.getStartDate()) || t.getDueDate().isAfter(form.getDueDate())))
            throw new RuleViolation("関連タスクがプロジェクトの期間外になるため変更できません。");
        if("COMPLETED".equals(form.getStatus()) && related.stream().anyMatch(t -> !"COMPLETED".equals(t.getStatus())))
            throw new RuleViolation("未完了のタスクがあるため完了に変更できません。");
        p.setName(form.getName()); p.setClientName(form.getClientName()); p.setManagerId(form.getManagerId());
        p.setStartDate(form.getStartDate()); p.setDueDate(form.getDueDate()); p.setStatus(form.getStatus()); p.setDescription(form.getDescription()); p.setUpdatedBy(actorId);
        projects.update(p);
    }
    @Transactional
    public void delete(Long id) {
        lock(id);
        if(!tasks.findByProjectId(id).isEmpty()) throw new RuleViolation("関連タスクが存在するため削除できません。");
        projects.delete(id);
    }
    @Transactional
    public Long create(ProjectForm form, Long actorId){
        Project p=new Project(); p.setName(form.getName()); p.setClientName(form.getClientName()); p.setManagerId(form.getManagerId());
        p.setStartDate(form.getStartDate()); p.setDueDate(form.getDueDate()); p.setStatus(form.getStatus()); p.setDescription(form.getDescription());
        p.setCreatedBy(actorId); p.setUpdatedBy(actorId); projects.insert(p); return p.getId();
    }
}
