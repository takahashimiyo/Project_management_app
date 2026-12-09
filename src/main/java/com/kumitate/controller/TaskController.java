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
    @GetMapping @org.springframework.transaction.annotation.Transactional(readOnly=true) public String list(jakarta.servlet.http.HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response, @AuthenticationPrincipal KumitateUser actor, Model model){
        model.addAttribute("users",service.users().stream().map(u -> new com.kumitate.dto.DashboardData.UserOption(u.getId(),u.getName())).toList());
        com.kumitate.dto.ListFilter filter;
        try {
            filter=com.kumitate.dto.ListFilter.from(request,true);
            var tasks=service.filtered(filter,actor.getId());
            model.addAttribute("exportUrl",filter.exportUrl(request.getContextPath(),true));
            model.addAttribute("excelExportUrl",filter.exportUrl(request.getContextPath(),true,true));
            model.addAttribute("filter",filter); model.addAttribute("tasks",tasks); model.addAttribute("total",service.total());
            model.addAttribute("projects",service.projects());
        } catch (IllegalArgumentException ex) {
            response.setStatus(400); model.addAttribute("filter",com.kumitate.dto.ListFilter.safeSelections(request,true));
            model.addAttribute("filterError",ex.getMessage() == null ? "絞り込み条件を確認してください。" : ex.getMessage());
        }
        return "tasks/list";
    }
    @GetMapping("/export") @org.springframework.transaction.annotation.Transactional(readOnly=true)
    public org.springframework.http.ResponseEntity<byte[]> export(jakarta.servlet.http.HttpServletRequest request, @AuthenticationPrincipal KumitateUser actor) {
        try {
            var filter = com.kumitate.dto.ListFilter.from(request, true);
            var rows = com.kumitate.service.ExportData.tasks(service, filter, actor.getId());
            return com.kumitate.service.CsvExport.response("tasks", com.kumitate.service.CsvExport.tasks(rows));
        } catch (IllegalArgumentException ex) {
            return com.kumitate.service.CsvExport.error(true, request.getContextPath(), "tasks");
        } catch (org.springframework.dao.DataAccessException | IllegalStateException ex) {
            return com.kumitate.service.CsvExport.error(false, request.getContextPath(), "tasks");
        }
    }
    @GetMapping("/export.xlsx") @org.springframework.transaction.annotation.Transactional(readOnly=true)
    public org.springframework.http.ResponseEntity<byte[]> exportExcel(jakarta.servlet.http.HttpServletRequest request, @AuthenticationPrincipal KumitateUser actor) {
        com.kumitate.dto.ListFilter filter;
        java.util.List<com.kumitate.service.ExportData.TaskRow> rows;
        try {
            filter = com.kumitate.dto.ListFilter.from(request, true);
            rows = com.kumitate.service.ExportData.tasks(service, filter, actor.getId());
        } catch (IllegalArgumentException ex) {
            return com.kumitate.service.ExcelExport.error(true, request.getContextPath(), "tasks");
        } catch (org.springframework.dao.DataAccessException | IllegalStateException ex) {
            return com.kumitate.service.ExcelExport.error(false, request.getContextPath(), "tasks");
        }
        try { return com.kumitate.service.ExcelExport.response("tasks", com.kumitate.service.ExcelExport.tasks(rows)); }
        catch (RuntimeException ex) { return com.kumitate.service.ExcelExport.error(false, request.getContextPath(), "tasks"); }
    }
    @GetMapping("/{id}") public String detail(@PathVariable Long id, Model model){var t=service.get(id);model.addAttribute("record",t);model.addAttribute("project",service.project(t.getProjectId()));model.addAttribute("assignee",service.user(t.getAssigneeId()));return "tasks/detail";}
    @GetMapping("/new") public String form(@RequestParam(required=false) Long projectId, Model model){TaskForm f=new TaskForm();f.setProjectId(projectId);f.setStatus("NOT_STARTED");f.setPriority("MEDIUM");model.addAttribute("taskForm",f);model.addAttribute("returnProjectId",projectId);choices(model);return "tasks/form";}
    @PostMapping public String create(@Valid @ModelAttribute TaskForm form, BindingResult errors, @RequestParam(required=false) Long returnProjectId, @AuthenticationPrincipal KumitateUser actor, Model model, RedirectAttributes flash){
        validate(form,errors);
        if(!errors.hasErrors()) try {Long id=service.create(form,actor.getId());flash.addFlashAttribute("success","タスクを登録しました。");return "redirect:/tasks/"+id;} catch(TaskService.RuleViolation ex){errors.reject("rule",ex.getMessage());} catch(DataAccessException ex){errors.reject("database","登録できませんでした。時間をおいて再度お試しください。");}
        model.addAttribute("returnProjectId",returnProjectId);choices(model);return "tasks/form";
    }
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id, Model model) {
        var task=service.get(id); var project=service.project(task.getProjectId());
        if ("COMPLETED".equals(project.getStatus())) { model.addAttribute("error","プロジェクトが完了しているため変更できません。"); return detail(id,model); }
        TaskForm form=new TaskForm(); form.setProjectId(task.getProjectId()); form.setName(task.getName()); form.setAssigneeId(task.getAssigneeId()); form.setStartDate(task.getStartDate()); form.setDueDate(task.getDueDate()); form.setStatus(task.getStatus()); form.setPriority(task.getPriority() == null ? "MEDIUM" : task.getPriority()); form.setDescription(task.getDescription());
        model.addAttribute("taskForm",form); model.addAttribute("editId",id); model.addAttribute("editProject",project); choices(model); return "tasks/form";
    }
    @PostMapping("/{id}/update") public String update(@PathVariable Long id, @Valid @ModelAttribute TaskForm form, BindingResult errors, @AuthenticationPrincipal KumitateUser actor, Model model, RedirectAttributes flash) {
        var task=service.get(id); validate(form,errors);
        if(!errors.hasErrors()) try { service.update(id,form,actor.getId()); flash.addFlashAttribute("success","タスクを更新しました。"); return "redirect:/tasks/"+id; }
        catch(TaskService.RuleViolation ex){errors.reject("rule",ex.getMessage());}
        catch(DataAccessException ex){errors.reject("database","更新できませんでした。時間をおいて再度お試しください。");}
        model.addAttribute("editId",id); model.addAttribute("editProject",service.project(task.getProjectId())); choices(model); return "tasks/form";
    }
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id, RedirectAttributes flash) {
        try {service.delete(id); flash.addFlashAttribute("success","タスクを削除しました。"); return "redirect:/tasks";}
        catch(TaskService.RuleViolation ex){flash.addFlashAttribute("error",ex.getMessage());}
        catch(DataAccessException ex){flash.addFlashAttribute("error","削除できませんでした。時間をおいて再度お試しください。");}
        return "redirect:/tasks/"+id;
    }
    private void validate(TaskForm form, BindingResult errors) {
        length(errors,"name",form.getName(),100);length(errors,"description",form.getDescription(),1000);
        if(form.getStatus()!=null && !Set.of("NOT_STARTED","IN_PROGRESS","COMPLETED").contains(form.getStatus())) errors.rejectValue("status","invalid","ステータスを選択してください。");
        if(form.getPriority()!=null && !form.getPriority().isBlank() && !Set.of("HIGH","MEDIUM","LOW").contains(form.getPriority())) errors.rejectValue("priority","invalid","優先度を選択してください。");
        if(form.getStartDate()!=null && form.getDueDate()!=null && form.getDueDate().isBefore(form.getStartDate())) errors.rejectValue("dueDate","order","納期は開始日以降にしてください。");
        if(form.getProjectId()!=null && service.project(form.getProjectId())==null) errors.rejectValue("projectId","invalid","登録済みのプロジェクトを選択してください。");
        if(form.getAssigneeId()!=null && service.user(form.getAssigneeId())==null) errors.rejectValue("assigneeId","invalid","登録済みの担当者を選択してください。");
    }
    private void choices(Model model){model.addAttribute("projects",service.projects());model.addAttribute("users",service.users());}
    private void length(BindingResult e,String field,String value,int max){if(value!=null && value.codePointCount(0,value.length())>max)e.rejectValue(field,"length",max+"文字以内で入力してください。");}
}
