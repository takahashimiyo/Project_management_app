package com.kumitate.controller;

import com.kumitate.config.SecurityConfig;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.model.Project;
import com.kumitate.security.KumitateUser;
import com.kumitate.security.AccountRevisions;
import com.kumitate.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@WebMvcTest(TaskController.class) @Import(SecurityConfig.class)
class TaskControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean TaskService service; @MockitoBean UserMapper users; @MockitoBean UserDetailsService details; @MockitoBean AccountRevisions revisions;
    KumitateUser principal(String role){User u=new User();u.setId(1L);u.setName("名前");u.setUsername("test");u.setRole(role);u.setPasswordHash("hash");when(users.findById(1L)).thenReturn(u);return new KumitateUser(u);}
    @Test void authorizationAndCsrf() throws Exception {
        mvc.perform(get("/tasks")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/tasks").with(user(principal("USER")))).andExpect(status().isOk());
        mvc.perform(get("/tasks/new").with(user(principal("USER")))).andExpect(status().isOk());
        mvc.perform(post("/tasks").with(user(principal("USER")))).andExpect(status().isForbidden());
        when(service.get(999L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        mvc.perform(get("/tasks/999").with(user(principal("ADMIN")))).andExpect(status().isNotFound());
    }
    @Test void priorityDefaultValidationAndSelectionArePreserved() throws Exception {
        when(service.project(1L)).thenReturn(new Project()); when(service.user(1L)).thenReturn(new User());
        when(service.create(any(), eq(1L))).thenReturn(42L);
        var auth = user(principal("USER"));
        mvc.perform(get("/tasks/new").with(auth)).andExpect(status().isOk())
            .andExpect(model().attribute("taskForm", hasProperty("priority", is("MEDIUM"))));
        for (String value : new String[]{"HIGH", "MEDIUM", "LOW"}) {
            mvc.perform(post("/tasks").with(auth).with(csrf()).param("projectId","1").param("name","タスク")
                .param("assigneeId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31")
                .param("status","NOT_STARTED").param("priority",value)).andExpect(redirectedUrl("/tasks/42"));
        }
        for (String value : new String[]{"", "INVALID", "high"}) {
            mvc.perform(post("/tasks").with(auth).with(csrf()).param("projectId","1").param("name","タスク")
                .param("assigneeId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31")
                .param("status","NOT_STARTED").param("priority",value))
                .andExpect(model().attributeHasFieldErrors("taskForm","priority"));
        }
        mvc.perform(post("/tasks").with(auth).with(csrf()).param("projectId","1").param("name","タスク")
            .param("assigneeId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31")
            .param("status","NOT_STARTED")).andExpect(model().attributeHasFieldErrors("taskForm","priority"));
        mvc.perform(post("/tasks").with(auth).with(csrf()).param("projectId","1").param("name","")
            .param("assigneeId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31")
            .param("status","NOT_STARTED").param("priority","LOW"))
            .andExpect(model().attributeHasFieldErrors("taskForm","name"))
            .andExpect(model().attribute("taskForm",hasProperty("priority",is("LOW"))));
        verify(service,times(3)).create(any(),eq(1L));
        var existing = new com.kumitate.model.Task(); existing.setId(5L); existing.setProjectId(1L);
        when(service.get(5L)).thenReturn(existing);
        for (String value : new String[]{"", "INVALID"}) {
            mvc.perform(post("/tasks/5/update").with(auth).with(csrf()).param("projectId","1").param("name","タスク")
                .param("assigneeId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31")
                .param("status","NOT_STARTED").param("priority",value))
                .andExpect(model().attributeHasFieldErrors("taskForm","priority"));
        }
        mvc.perform(post("/tasks/5/update").with(auth).with(csrf()).param("projectId","1").param("name","タスク")
            .param("assigneeId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31")
            .param("status","NOT_STARTED")).andExpect(model().attributeHasFieldErrors("taskForm","priority"));
        verify(service,never()).update(anyLong(),any(),anyLong());
    }
    @Test void validatesAndCreatesForBothRoles() throws Exception {
        when(service.project(1L)).thenReturn(new Project());when(service.user(1L)).thenReturn(new User());when(service.create(any(),eq(1L))).thenReturn(42L);
        for(String role:new String[]{"USER","ADMIN"}) mvc.perform(post("/tasks").with(user(principal(role))).with(csrf()).param("priority","MEDIUM").param("projectId","1").param("name","タスク").param("assigneeId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","COMPLETED"))
            .andExpect(redirectedUrl("/tasks/42")).andExpect(flash().attributeExists("success"));
        mvc.perform(post("/tasks").with(user(principal("USER"))).with(csrf()).param("priority","MEDIUM").param("projectId","999").param("name"," ").param("assigneeId","999").param("startDate","2026-12-31").param("dueDate","2026-12-01").param("status","BAD"))
            .andExpect(model().attributeHasFieldErrors("taskForm","projectId","name","assigneeId","dueDate","status"));
        mvc.perform(post("/tasks").with(user(principal("USER"))).with(csrf()).param("name","a".repeat(101)).param("description","b".repeat(1001)).param("startDate","bad"))
            .andExpect(model().attributeHasFieldErrors("taskForm","projectId","name","assigneeId","startDate","dueDate","status","description"));
    }
    @Test void editDeleteAuthorizationAndValidation() throws Exception {
        var task=new com.kumitate.model.Task(); task.setId(5L); task.setProjectId(1L); task.setName("元の名前");
        var project=new Project(); project.setId(1L); project.setName("案件"); project.setStatus("IN_PROGRESS");
        when(service.get(5L)).thenReturn(task); when(service.project(1L)).thenReturn(project); when(service.user(1L)).thenReturn(new User());
        for(String role:new String[]{"USER","ADMIN"}) {
            mvc.perform(get("/tasks/5/edit").with(user(principal(role)))).andExpect(status().isOk()).andExpect(model().attributeExists("taskForm"));
            mvc.perform(post("/tasks/5/update").with(user(principal(role))).with(csrf()).param("priority","MEDIUM").param("projectId","1").param("name","変更").param("assigneeId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","COMPLETED")).andExpect(redirectedUrl("/tasks/5"));
        }
        mvc.perform(post("/tasks/5/update").with(user(principal("USER"))).with(csrf()).param("priority","MEDIUM").param("projectId","999").param("name"," ").param("assigneeId","999").param("startDate","2026-12-31").param("dueDate","2026-12-01").param("status","BAD")).andExpect(model().attributeHasFieldErrors("taskForm","projectId","name","assigneeId","dueDate","status"));
        mvc.perform(post("/tasks/5/update").with(user(principal("USER")))).andExpect(status().isForbidden());
        mvc.perform(post("/tasks/5/delete").with(user(principal("USER"))).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/tasks/5/delete").with(user(principal("ADMIN")))).andExpect(status().isForbidden());
        mvc.perform(get("/tasks/5/delete").with(user(principal("ADMIN")))).andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/tasks/5/delete").with(user(principal("ADMIN"))).with(csrf())).andExpect(redirectedUrl("/tasks"));
        mvc.perform(get("/tasks/5/edit")).andExpect(redirectedUrl("/login"));
        when(service.get(999L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        mvc.perform(get("/tasks/999/edit").with(user(principal("ADMIN")))).andExpect(status().isNotFound());
        verify(service).delete(5L);
    }
}
