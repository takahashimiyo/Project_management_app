package com.kumitate.controller;

import com.kumitate.form.ProjectForm;
import com.kumitate.dto.GanttChart;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.kumitate.model.Project;
import com.kumitate.security.KumitateUser;
import com.kumitate.service.ProjectService;
import com.kumitate.service.JapaneseHolidays;
import jakarta.validation.Valid;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/projects")
public class ProjectController {
    private final ProjectService service;
    public ProjectController(ProjectService service){this.service=service;}
    @ModelAttribute void layout(@AuthenticationPrincipal KumitateUser user, Model model){
        model.addAttribute("displayName",user.getDisplayName()); model.addAttribute("roleLabel",user.getRoleLabel());
        model.addAttribute("isAdmin","ADMIN".equals(user.getRole())); model.addAttribute("activeMenu","projects");
    }
    @GetMapping @org.springframework.transaction.annotation.Transactional(readOnly=true) public String list(jakarta.servlet.http.HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response, @AuthenticationPrincipal KumitateUser actor, Model model){
        var users = service.managers();
        model.addAttribute("managers", users.stream().map(u -> new com.kumitate.dto.DashboardData.UserOption(u.getId(),u.getName())).toList());
        model.addAttribute("managerOptions", ProjectService.managerOptions(users));
        com.kumitate.dto.ListFilter filter;
        try {
            filter=com.kumitate.dto.ListFilter.from(request,false);
            model.addAttribute("projects",service.filtered(filter, actor.getId()));
            model.addAttribute("exportUrl",filter.exportUrl(request.getContextPath(),false));
            model.addAttribute("excelExportUrl",filter.exportUrl(request.getContextPath(),false,true));
            model.addAttribute("total",service.total());
            model.addAttribute("progress",service.allTasks().stream().collect(Collectors.groupingBy(t -> t.getProjectId(), Collectors.collectingAndThen(Collectors.toList(),ProjectService::progress))));
        }
        catch (IllegalArgumentException ex) {
            response.setStatus(400); filter=com.kumitate.dto.ListFilter.safeSelections(request,false);
            model.addAttribute("filterError",ex.getMessage() == null ? "絞り込み条件を確認してください。" : ex.getMessage());
        }
        model.addAttribute("filter",filter);
        model.addAttribute("clients",service.clientOptions(filter.client()));
        return "projects/list";
    }
    @GetMapping("/export") @org.springframework.transaction.annotation.Transactional(readOnly=true)
    public org.springframework.http.ResponseEntity<byte[]> export(jakarta.servlet.http.HttpServletRequest request, @AuthenticationPrincipal KumitateUser actor) {
        try {
            var filter = com.kumitate.dto.ListFilter.from(request, false);
            var rows = com.kumitate.service.ExportData.projects(service, filter, actor.getId());
            return com.kumitate.service.CsvExport.response("projects", com.kumitate.service.CsvExport.projects(rows));
        } catch (IllegalArgumentException ex) {
            return com.kumitate.service.CsvExport.error(true, request.getContextPath(), "projects");
        } catch (org.springframework.dao.DataAccessException | IllegalStateException ex) {
            return com.kumitate.service.CsvExport.error(false, request.getContextPath(), "projects");
        }
    }
    @GetMapping("/export.xlsx") @org.springframework.transaction.annotation.Transactional(readOnly=true)
    public org.springframework.http.ResponseEntity<byte[]> exportExcel(jakarta.servlet.http.HttpServletRequest request, @AuthenticationPrincipal KumitateUser actor) {
        com.kumitate.dto.ListFilter filter;
        java.util.List<com.kumitate.service.ExportData.ProjectRow> rows;
        try {
            filter = com.kumitate.dto.ListFilter.from(request, false);
            rows = com.kumitate.service.ExportData.projects(service, filter, actor.getId());
        } catch (IllegalArgumentException ex) {
            return com.kumitate.service.ExcelExport.error(true, request.getContextPath(), "projects");
        } catch (org.springframework.dao.DataAccessException | IllegalStateException ex) {
            return com.kumitate.service.ExcelExport.error(false, request.getContextPath(), "projects");
        }
        try { return com.kumitate.service.ExcelExport.response("projects", com.kumitate.service.ExcelExport.projects(rows)); }
        catch (RuntimeException ex) { return com.kumitate.service.ExcelExport.error(false, request.getContextPath(), "projects"); }
    }
    @GetMapping("/{id}") @org.springframework.transaction.annotation.Transactional(readOnly=true)
    public String detail(@PathVariable Long id, @RequestParam(defaultValue="detail") String tab, jakarta.servlet.http.HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response, Model model){
        if(id<=0 || !Set.of("detail","gantt").contains(tab)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if("gantt".equals(tab)) return schedule(id,request,response,model);
        Project p=service.get(id);
        Long assignee;
        try { assignee=assignee(request); } catch (IllegalArgumentException ex) { return ganttError(p,response,model); }
        var tasks=service.tasks(id);model.addAttribute("filterAssignee",assignee);model.addAttribute("record",p);model.addAttribute("manager",service.manager(p.getManagerId()));model.addAttribute("managers",service.managers());model.addAttribute("tasks",tasks);model.addAttribute("progress",ProjectService.progress(tasks));model.addAttribute("counts",tasks.stream().collect(Collectors.groupingBy(t -> t.getStatus(),Collectors.counting())));return "projects/detail";
    }
    @GetMapping("/{id}/schedule") @org.springframework.transaction.annotation.Transactional(readOnly=true)
    public String schedule(@PathVariable Long id, jakarta.servlet.http.HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response, Model model) {
        if(id <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Project project = service.get(id);
        Long assignee;
        try { assignee=assignee(request); } catch (IllegalArgumentException ex) { return ganttError(project,response,model); }
        var tasks = service.tasks(id);
        var users = service.managers();
        var ids = tasks.stream().map(t -> t.getAssigneeId()).collect(Collectors.toSet());
        model.addAttribute("record", project);
        model.addAttribute("managers", users.stream().map(u -> new com.kumitate.dto.DashboardData.UserOption(u.getId(),u.getName())).toList());
        model.addAttribute("assigneeOptions", ProjectService.managerOptions(users).stream().filter(u -> ids.contains(u.id())).toList());
        model.addAttribute("filterAssignee",assignee);
        model.addAttribute("outsideAssignee",assignee != null && !ids.contains(assignee));
        model.addAttribute("totalTasks",tasks.size());
        model.addAttribute("progress", ProjectService.progress(tasks));
        model.addAttribute("counts", tasks.stream().collect(Collectors.groupingBy(t -> t.getStatus(), Collectors.counting())));
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
        model.addAttribute("today", today);
        model.addAttribute("holidays", JapaneseHolidays.dates());
        model.addAttribute("chart", GanttChart.create(project, tasks, today).withAssignee(assignee));
        return "projects/schedule";
    }
    private Long assignee(jakarta.servlet.http.HttpServletRequest request) {
        String[] values=request.getParameterValues("assigneeId");
        if(values==null) return null;
        if(values.length!=1 || !values[0].matches("[1-9][0-9]{0,18}")) throw new IllegalArgumentException();
        Long id;
        try { id=Long.valueOf(values[0]); } catch(NumberFormatException ex) { throw new IllegalArgumentException(); }
        if(service.manager(id)==null) throw new IllegalArgumentException();
        return id;
    }
    private String ganttError(Project project, jakarta.servlet.http.HttpServletResponse response, Model model) {
        response.setStatus(400); model.addAttribute("record",project); return "projects/gantt-error";
    }
    @GetMapping("/new") public String form(Model model){ProjectForm form=new ProjectForm();form.setStatus("NOT_STARTED");model.addAttribute("projectForm",form);model.addAttribute("managers",service.managers());return "projects/form";}
    @PostMapping public String create(@Valid @ModelAttribute ProjectForm form, BindingResult errors, @AuthenticationPrincipal KumitateUser actor, Model model, RedirectAttributes flash){
        validate(form,errors);
        if(!errors.hasErrors()) try {Long id=service.create(form,actor.getId());flash.addFlashAttribute("success","プロジェクトを登録しました。");return "redirect:/projects/"+id;} catch(DataAccessException ex){errors.reject("database","登録できませんでした。時間をおいて再度お試しください。");}
        model.addAttribute("managers",service.managers());return "projects/form";
    }
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id, Model model){
        Project p=service.get(id); ProjectForm form=new ProjectForm();
        form.setName(p.getName()); form.setClientName(p.getClientName()); form.setManagerId(p.getManagerId()); form.setStartDate(p.getStartDate()); form.setDueDate(p.getDueDate()); form.setStatus(p.getStatus()); form.setDescription(p.getDescription());
        model.addAttribute("projectForm",form); model.addAttribute("editId",id); model.addAttribute("managers",service.managers()); return "projects/form";
    }
    @PostMapping("/{id}/edit") public String update(@PathVariable Long id, @Valid @ModelAttribute ProjectForm form, BindingResult errors, @AuthenticationPrincipal KumitateUser actor, Model model, RedirectAttributes flash){
        service.get(id); validate(form,errors);
        if(!errors.hasErrors()) try { service.update(id,form,actor.getId()); flash.addFlashAttribute("success","プロジェクトを更新しました。"); return "redirect:/projects/"+id; }
        catch(ProjectService.RuleViolation ex){errors.reject("rule",ex.getMessage());}
        catch(DataAccessException ex){errors.reject("database","更新できませんでした。時間をおいて再度お試しください。");}
        model.addAttribute("editId",id); model.addAttribute("managers",service.managers()); return "projects/form";
    }
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id, RedirectAttributes flash){
        try {service.delete(id); flash.addFlashAttribute("success","プロジェクトを削除しました。"); return "redirect:/projects";}
        catch(ProjectService.RuleViolation ex){flash.addFlashAttribute("error",ex.getMessage());}
        catch(DataAccessException ex){flash.addFlashAttribute("error","削除できませんでした。関連データを確認し、再度お試しください。");}
        return "redirect:/projects/"+id;
    }
    private void validate(ProjectForm form, BindingResult errors){
        length(errors,"name",form.getName(),100); length(errors,"clientName",form.getClientName(),100); length(errors,"description",form.getDescription(),1000);
        if(form.getStatus()!=null && !Set.of("NOT_STARTED","IN_PROGRESS","COMPLETED").contains(form.getStatus())) errors.rejectValue("status","invalid","ステータスを選択してください。");
        if(form.getStartDate()!=null && form.getDueDate()!=null && form.getDueDate().isBefore(form.getStartDate())) errors.rejectValue("dueDate","order","納期は開始日以降にしてください。");
        if(form.getManagerId()!=null && service.manager(form.getManagerId())==null) errors.rejectValue("managerId","invalid","登録済みの担当者を選択してください。");
    }
    private void length(BindingResult errors,String field,String value,int max){if(value!=null && value.codePointCount(0,value.length())>max) errors.rejectValue(field,"length",max+"文字以内で入力してください。");}
}
