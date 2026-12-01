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
    @Test void validatesAndCreatesForBothRoles() throws Exception {
        when(service.project(1L)).thenReturn(new Project());when(service.user(1L)).thenReturn(new User());when(service.create(any(),eq(1L))).thenReturn(42L);
        for(String role:new String[]{"USER","ADMIN"}) mvc.perform(post("/tasks").with(user(principal(role))).with(csrf()).param("projectId","1").param("name","タスク").param("assigneeId","1").param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","COMPLETED"))
            .andExpect(redirectedUrl("/tasks/42")).andExpect(flash().attributeExists("success"));
        mvc.perform(post("/tasks").with(user(principal("USER"))).with(csrf()).param("projectId","999").param("name"," ").param("assigneeId","999").param("startDate","2026-12-31").param("dueDate","2026-12-01").param("status","BAD"))
            .andExpect(model().attributeHasFieldErrors("taskForm","projectId","name","assigneeId","dueDate","status"));
        mvc.perform(post("/tasks").with(user(principal("USER"))).with(csrf()).param("name","a".repeat(101)).param("description","b".repeat(1001)).param("startDate","bad"))
            .andExpect(model().attributeHasFieldErrors("taskForm","projectId","name","assigneeId","startDate","dueDate","status","description"));
    }
}
