package com.kumitate.controller;

import com.kumitate.config.SecurityConfig;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.model.Project;
import java.time.LocalDate;
import com.kumitate.security.KumitateUser;
import com.kumitate.security.AccountRevisions;
import com.kumitate.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProjectController.class) @Import(SecurityConfig.class)
class ProjectControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ProjectService service; @MockitoBean UserMapper users; @MockitoBean UserDetailsService details; @MockitoBean AccountRevisions revisions;
    KumitateUser principal(String role){User u=new User();u.setId(1L);u.setName("名前");u.setUsername("test");u.setRole(role);u.setPasswordHash("hash");when(users.findById(1L)).thenReturn(u);return new KumitateUser(u);}
    @Test @EnabledIfEnvironmentVariable(named="KUMITATE_GANTT_BENCH",matches="true")
    void measureLongGanttRendering() throws Exception {
        var start=LocalDate.of(2026,1,1); var auth=user(principal("ADMIN"));
        for (int months : new int[]{3,6,12,36,60}) for (int count : new int[]{10,50,100}) {
            Project p=new Project(); p.setId(42L); p.setName("性能検証"); p.setStartDate(start); p.setDueDate(start.plusMonths(months).minusDays(1)); p.setStatus("IN_PROGRESS");
            var rows=new java.util.ArrayList<com.kumitate.model.Task>();
            for(int i=0;i<count;i++){var task=new com.kumitate.model.Task();task.setId((long)i+1);task.setName("検証タスク"+i);task.setStartDate(start);task.setDueDate(p.getDueDate());task.setStatus("IN_PROGRESS");rows.add(task);}
            when(service.get(42L)).thenReturn(p); when(service.tasks(42L)).thenReturn(rows);
            mvc.perform(get("/projects/42/schedule").with(auth)).andExpect(status().isOk());
            long started=System.nanoTime(); var result=mvc.perform(get("/projects/42/schedule").with(auth)).andExpect(status().isOk()).andReturn(); long elapsed=System.nanoTime()-started;
            String html=result.getResponse().getContentAsString(); long days=java.time.temporal.ChronoUnit.DAYS.between(start,p.getDueDate())+1;
            assertEquals(days, html.split("class=\"gantt-day ",-1).length-1); assertEquals(count,html.split("class=\"gantt-track\"",-1).length-1);
            assertTrue(html.contains("title=\""+start+"\"")); assertTrue(html.contains("title=\""+p.getDueDate()+"\""));
            assertTrue(html.contains("left:calc(0 * 42px);width:calc("+days+" * 42px)"));
            System.out.printf("GANTT_BENCH months=%d tasks=%d days=%d width_px=%d html_bytes=%d elapsed_ms=%.1f%n",months,count,days,days*42,result.getResponse().getContentAsByteArray().length,elapsed/1_000_000.0);
        }
    }
    @Test void weekdayHolidayIsStyledLikeWeekend() throws Exception {
        Project p=new Project(); p.setId(42L); p.setName("祝日確認"); p.setStartDate(LocalDate.parse("2026-09-21")); p.setDueDate(LocalDate.parse("2026-09-24")); p.setStatus("IN_PROGRESS");
        when(service.get(42L)).thenReturn(p);
        mvc.perform(get("/projects/42/schedule").with(user(principal("USER"))))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"gantt-day  weekend \" title=\"2026-09-22\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"gantt-day   \" title=\"2026-09-24\"")));
    }
    @Test void yearBoundaryAndDatesOutsideHolidayDataKeepWorking() throws Exception {
        Project p=new Project(); p.setId(42L); p.setName("年またぎ"); p.setStartDate(LocalDate.parse("2027-12-31")); p.setDueDate(LocalDate.parse("2028-01-03")); p.setStatus("IN_PROGRESS");
        var task=new com.kumitate.model.Task(); task.setId(7L); task.setName("年またぎタスク"); task.setStartDate(p.getStartDate()); task.setDueDate(p.getDueDate()); task.setStatus("IN_PROGRESS");
        when(service.get(42L)).thenReturn(p); when(service.tasks(42L)).thenReturn(java.util.List.of(task));
        mvc.perform(get("/projects/42/schedule").with(user(principal("USER")))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("title=\"2028-01-03\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("left:calc(0 * 42px);width:calc(4 * 42px)")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("元日"))));
    }
    @Test void scheduleAccessAndProjectScope() throws Exception {
        Project p=new Project(); p.setId(42L); p.setName("対象案件"); p.setStartDate(LocalDate.parse("2026-12-01")); p.setDueDate(LocalDate.parse("2026-12-31")); p.setStatus("COMPLETED");
        when(service.get(42L)).thenReturn(p);
        mvc.perform(get("/projects/42/schedule")).andExpect(redirectedUrl("/login"));
        for (String role : new String[]{"USER", "ADMIN"}) mvc.perform(get("/projects/42/schedule").with(user(principal(role))))
            .andExpect(status().isOk()).andExpect(view().name("projects/schedule")).andExpect(content().string(org.hamcrest.Matchers.containsString("関連タスクはありません。")));
        verify(service, times(2)).tasks(42L);
        com.kumitate.model.Task task = new com.kumitate.model.Task(); task.setId(7L); task.setName("対象タスク"); task.setStartDate(p.getStartDate()); task.setDueDate(p.getStartDate()); task.setStatus("IN_PROGRESS");
        when(service.tasks(42L)).thenReturn(java.util.List.of(task));
        mvc.perform(get("/projects/42/schedule").with(user(principal("USER")))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("対象タスク")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("IN_PROGRESS")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("width:calc(1 * 42px)")));
        when(service.get(999L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        mvc.perform(get("/projects/999/schedule").with(user(principal("USER")))).andExpect(status().isNotFound());
    }
    @Test void accessAndCsrf() throws Exception {
        mvc.perform(get("/projects")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/projects").with(user(principal("USER")))).andExpect(status().isOk());
        mvc.perform(get("/projects/new").with(user(principal("USER")))).andExpect(status().isForbidden());
        mvc.perform(get("/projects/new").with(user(principal("ADMIN")))).andExpect(status().isOk());
        mvc.perform(post("/projects").with(user(principal("USER"))).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/projects").with(user(principal("ADMIN")))).andExpect(status().isForbidden());
        when(service.get(999L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        mvc.perform(get("/projects/999").with(user(principal("USER")))).andExpect(status().isNotFound());
    }
    @Test void validatesAndCreates() throws Exception {
        when(service.manager(1L)).thenReturn(new User()); when(service.create(any(),eq(1L))).thenReturn(42L);
        mvc.perform(post("/projects").with(user(principal("ADMIN"))).with(csrf()).param("name","案件").param("managerId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","NOT_STARTED"))
            .andExpect(redirectedUrl("/projects/42")).andExpect(flash().attributeExists("success"));
        mvc.perform(post("/projects").with(user(principal("ADMIN"))).with(csrf()).param("name"," ").param("managerId","999").param("startDate","2026-12-31").param("dueDate","2026-12-01").param("status","BAD"))
            .andExpect(model().attributeHasFieldErrors("projectForm","name","managerId","dueDate","status"));
        mvc.perform(post("/projects").with(user(principal("ADMIN"))).with(csrf()).param("name","a".repeat(101)).param("startDate","invalid").param("clientName","b".repeat(101)).param("description","c".repeat(1001)))
            .andExpect(model().attributeHasFieldErrors("projectForm","name","clientName","description","startDate","dueDate","managerId","status"));
    }
    @Test void editDeleteAccessAndValidation() throws Exception {
        Project p=new Project(); p.setId(42L); p.setName("既存案件"); p.setManagerId(1L); p.setStartDate(LocalDate.parse("2026-12-01")); p.setDueDate(LocalDate.parse("2026-12-31")); p.setStatus("NOT_STARTED");
        when(service.get(42L)).thenReturn(p); when(service.manager(1L)).thenReturn(new User());
        mvc.perform(get("/projects/42/edit")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/projects/42/edit").with(user(principal("USER")))).andExpect(status().isForbidden());
        mvc.perform(get("/projects/42/edit").with(user(principal("ADMIN")))).andExpect(status().isOk()).andExpect(model().attributeExists("projectForm"));
        mvc.perform(post("/projects/42/delete").with(user(principal("USER"))).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/projects/42/delete").with(user(principal("ADMIN")))).andExpect(status().isForbidden());
        mvc.perform(post("/projects/42/edit").with(user(principal("ADMIN"))).with(csrf()).param("name"," ").param("managerId","999").param("startDate","bad").param("status","BAD"))
            .andExpect(model().attributeHasFieldErrors("projectForm","name","managerId","startDate","dueDate","status"));
        mvc.perform(post("/projects/42/edit").with(user(principal("ADMIN"))).with(csrf()).param("name","変更").param("managerId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","IN_PROGRESS"))
            .andExpect(redirectedUrl("/projects/42")).andExpect(flash().attributeExists("success"));
        doThrow(new ProjectService.RuleViolation("関連タスクが存在するため削除できません。")).when(service).delete(42L);
        mvc.perform(post("/projects/42/delete").with(user(principal("ADMIN"))).with(csrf())).andExpect(redirectedUrl("/projects/42")).andExpect(flash().attributeExists("error"));
        when(service.get(999L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        mvc.perform(get("/projects/999/edit").with(user(principal("ADMIN")))).andExpect(status().isNotFound());
    }
}
