package com.kumitate.controller;

import com.kumitate.config.SecurityConfig;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import com.kumitate.service.ProjectService;
import com.kumitate.service.TaskService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({ProjectController.class, TaskController.class}) @Import(SecurityConfig.class)
class CsvExportControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean UserMapper users;
    @MockitoBean UserDetailsService details;
    @MockitoBean com.kumitate.security.AccountRevisions revisions;
    @MockitoBean ProjectService projects;
    @MockitoBean TaskService tasks;
    KumitateUser actor;
    @BeforeEach void setup() {
        User u = new User(); u.setId(7L); u.setUsername("actor"); u.setName("利用者"); u.setRole("USER"); u.setPasswordHash("secret");
        actor = new KumitateUser(u); when(users.findById(7L)).thenReturn(u);
        when(projects.managers()).thenReturn(List.of(u)); when(projects.allTasks()).thenReturn(List.of());
        when(projects.filtered(any(), anyLong())).thenReturn(List.of());
        when(tasks.users()).thenReturn(List.of(u)); when(tasks.projects()).thenReturn(List.of()); when(tasks.filtered(any(), anyLong())).thenReturn(List.of());
    }
    @Test void exportsHeadersAndUsesAuthenticatedActor() throws Exception {
        var response = mvc.perform(get("/projects/export").with(user(actor)).param("completion","incomplete").param("client","日本 &+😀").param("manager","me"))
            .andExpect(status().isOk()).andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(header().string("Content-Disposition", matchesPattern("attachment; filename=\"?kumitate_projects_[0-9]{8}_[0-9]{6}\\.csv\"?")))
            .andReturn().getResponse();
        assertTrue(new String(response.getContentAsByteArray(), StandardCharsets.UTF_8).startsWith("\ufeff\"案件名\""));
        verify(projects).filtered(argThat(f -> "incomplete".equals(f.completion()) && "日本 &+😀".equals(f.client()) && "me".equals(f.manager())), eq(7L));
        mvc.perform(get("/tasks/export").with(user(actor)).param("completion","incomplete").param("due","through7").param("assignee","me"))
            .andExpect(status().isOk()).andExpect(header().string("Content-Disposition", containsString("kumitate_tasks_")));
        verify(tasks).filtered(argThat(f -> "through7".equals(f.due()) && "me".equals(f.assignee()) && "incomplete".equals(f.completion())), eq(7L));
    }
    @Test void invalidConditionsNeverExportAllAndAuthenticationIsRequired() throws Exception {
        mvc.perform(get("/projects/export").with(user(actor)).param("status","BAD")).andExpect(status().isBadRequest());
        mvc.perform(get("/projects/export").with(user(actor)).param("manager","me","me")).andExpect(status().isBadRequest());
        mvc.perform(get("/tasks/export").with(user(actor)).param("status","COMPLETED").param("due","today")).andExpect(status().isBadRequest());
        verify(projects, never()).filtered(any(), anyLong()); verify(tasks, never()).filtered(any(), anyLong());
        mvc.perform(get("/projects/export")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/tasks/export")).andExpect(redirectedUrl("/login"));
    }
    @Test void appliedConditionsAreRenderedInExportLinkAndErrorsHideIt() throws Exception {
        when(projects.clientOptions(any())).thenReturn(List.of());
        mvc.perform(get("/projects").with(user(actor)).param("client","A &+😀").param("manager","me"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("/projects/export?client=A%20%26%2B%F0%9F%98%80&amp;manager=me")));
        mvc.perform(get("/tasks").with(user(actor)).param("status","bad"))
            .andExpect(status().isBadRequest()).andExpect(content().string(not(containsString("CSV出力"))));
        mvc.perform(get("/tasks").with(user(actor))).andExpect(status().isOk())
            .andExpect(content().string(containsString("href=\"/tasks/export\"")));
    }
    @Test void adminCanDownloadAndFailureIsNotACsv() throws Exception {
        User admin = new User(); admin.setId(8L); admin.setUsername("admin"); admin.setName("管理者"); admin.setRole("ADMIN"); admin.setPasswordHash("secret");
        when(users.findById(8L)).thenReturn(admin);
        mvc.perform(get("/projects/export").with(user(new KumitateUser(admin)))).andExpect(status().isOk());
        mvc.perform(get("/tasks/export").with(user(new KumitateUser(admin)))).andExpect(status().isOk());
        when(tasks.filtered(any(), eq(7L))).thenThrow(new org.springframework.dao.DataAccessResourceFailureException("internal"));
        mvc.perform(get("/tasks/export").with(user(actor))).andExpect(status().isInternalServerError())
            .andExpect(header().doesNotExist("Content-Disposition"))
            .andExpect(content().string(containsString("出力できませんでした")))
            .andExpect(content().string(not(containsString("internal"))));
    }
}
