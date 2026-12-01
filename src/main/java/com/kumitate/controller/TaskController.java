package com.kumitate.controller;

import com.kumitate.form.TaskForm;
import com.kumitate.security.KumitateUser;
import com.kumitate.service.TaskService;
import jakarta.validation.Valid;
import java.util.Set;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/tasks")
public class TaskController {
    private final TaskService service;
    public TaskController(TaskService service){this.service=service;}
    @ModelAttribute void layout(@AuthenticationPrincipal KumitateUser user, Model model){model.addAttribute("displayName",user.getDisplayName());model.addAttribute("roleLabel",user.getRoleLabel());model.addAttribute("isAdmin","ADMIN".equals(user.getRole()));model.addAttribute("activeMenu","tasks");}
    @GetMapping public String list(Model model){model.addAttribute("tasks",service.all());model.addAttribute("projects",service.projects());model.addAttribute("users",service.users());return "tasks/list";}
    @GetMapping("/{id}") public String detail(@PathVariable Long id, Model model){var t=service.get(id);model.addAttribute("record",t);model.addAttribute("project",service.project(t.getProjectId()));model.addAttribute("assignee",service.user(t.getAssigneeId()));return "tasks/detail";}
    @GetMapping("/new") public String form(@RequestParam(required=false) Long projectId, Model model){TaskForm f=new TaskForm();f.setProjectId(projectId);f.setStatus("NOT_STARTED");model.addAttribute("taskForm",f);model.addAttribute("returnProjectId",projectId);choices(model);return "tasks/form";}
    @PostMapping public String create(@Valid @ModelAttribute TaskForm form, BindingResult errors, @RequestParam(required=false) Long returnProjectId, @AuthenticationPrincipal KumitateUser actor, Model model, RedirectAttributes flash){
        length(errors,"name",form.getName(),100);length(errors,"description",form.getDescription(),1000);
        if(form.getStatus()!=null && !Set.of("NOT_STARTED","IN_PROGRESS","COMPLETED").contains(form.getStatus())) errors.rejectValue("status","invalid","ステータスを選択してください。");
        if(form.getStartDate()!=null && form.getDueDate()!=null && form.getDueDate().isBefore(form.getStartDate())) errors.rejectValue("dueDate","order","納期は開始日以降にしてください。");
        if(form.getProjectId()!=null && service.project(form.getProjectId())==null) errors.rejectValue("projectId","invalid","登録済みのプロジェクトを選択してください。");
        if(form.getAssigneeId()!=null && service.user(form.getAssigneeId())==null) errors.rejectValue("assigneeId","invalid","登録済みの担当者を選択してください。");
        if(!errors.hasErrors()) try {Long id=service.create(form,actor.getId());flash.addFlashAttribute("success","タスクを登録しました。");return "redirect:/tasks/"+id;} catch(TaskService.RuleViolation ex){errors.reject("rule",ex.getMessage());} catch(DataAccessException ex){errors.reject("database","登録できませんでした。時間をおいて再度お試しください。");}
        model.addAttribute("returnProjectId",returnProjectId);choices(model);return "tasks/form";
    }
    private void choices(Model model){model.addAttribute("projects",service.projects());model.addAttribute("users",service.users());}
    private void length(BindingResult e,String field,String value,int max){if(value!=null && value.codePointCount(0,value.length())>max)e.rejectValue(field,"length",max+"文字以内で入力してください。");}
}
