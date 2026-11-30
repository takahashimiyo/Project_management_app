package com.kumitate.controller;

import com.kumitate.config.SecurityConfig;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import com.kumitate.security.AccountRevisions;
import com.kumitate.service.ProjectService;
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

@WebMvcTest(ProjectController.class) @Import(SecurityConfig.class)
class ProjectControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ProjectService service; @MockitoBean UserMapper users; @MockitoBean UserDetailsService details; @MockitoBean AccountRevisions revisions;
    KumitateUser principal(String role){User u=new User();u.setId(1L);u.setName("名前");u.setUsername("test");u.setRole(role);u.setPasswordHash("hash");when(users.findById(1L)).thenReturn(u);return new KumitateUser(u);}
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
}
