package com.kumitate.controller;

import com.kumitate.config.SecurityConfig;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import com.kumitate.service.ProjectService;
import com.kumitate.service.TaskService;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({ProjectController.class,TaskController.class}) @Import(SecurityConfig.class)
class ListFilterControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean UserMapper users;
    @MockitoBean UserDetailsService details;
    @MockitoBean com.kumitate.security.AccountRevisions revisions;
    @MockitoBean ProjectService projects;
    @MockitoBean TaskService tasks;
    KumitateUser principal;
    @BeforeEach void setup() {
        User u=new User(); u.setId(7L); u.setName("利用者"); u.setUsername("test"); u.setRole("USER"); u.setPasswordHash("secret-hash");
        principal=new KumitateUser(u); when(users.findById(7L)).thenReturn(u);
        when(tasks.users()).thenReturn(List.of(u)); when(tasks.filtered(any(),anyLong())).thenReturn(List.of());
        when(projects.filtered(any(),anyLong())).thenReturn(List.of()); when(projects.managers()).thenReturn(List.of()); when(projects.allTasks()).thenReturn(List.of());
        when(tasks.total()).thenReturn(9L); when(projects.total()).thenReturn(4L);
    }
    @Test void invalidConditionsNeverQueryResults() throws Exception {
        String[][] bad={{"status","bad"},{"completion",""},{"due","all"},{"assignee","0"},{"assignee","-1"},{"assignee","9999999999999999999"},{"assignee","1 OR 1=1"}};
        for (String[] pair:bad) mvc.perform(get("/tasks").with(user(principal)).param(pair[0],pair[1]))
            .andExpect(status().isBadRequest()).andExpect(content().string(containsString("絞り込み条件を確認")))
            .andExpect(content().string(not(containsString("表示件数："))));
        mvc.perform(get("/tasks").with(user(principal)).param("status","NOT_STARTED","NOT_STARTED")).andExpect(status().isBadRequest());
        mvc.perform(get("/tasks").with(user(principal)).param("due","today","overdue")).andExpect(status().isBadRequest());
        mvc.perform(get("/tasks").with(user(principal)).param("status","COMPLETED").param("due","today")).andExpect(status().isBadRequest());
        mvc.perform(get("/projects").with(user(principal)).param("completion","incomplete").param("status","IN_PROGRESS")).andExpect(status().isBadRequest());
        verify(tasks,never()).filtered(any(),anyLong()); verify(projects,never()).filtered(any(),anyLong());
        verify(tasks,never()).total(); verify(projects,never()).total();
    }
    @Test void zeroResultAndValidStateAreRendered() throws Exception {
        mvc.perform(get("/tasks").with(user(principal)).param("due","today").param("assignee","me"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("表示件数：0件 / 全9件")))
            .andExpect(content().string(containsString("条件に該当するタスクはありません。")))
            .andExpect(content().string(containsString("絞り込み中")))
            .andExpect(content().string(not(containsString("secret-hash"))))
            .andExpect(content().string(containsString("value=\"today\" selected=\"selected\"")));
        verify(tasks).filtered(argThat(f -> f.status()==null && f.completion()==null && "today".equals(f.due()) && "me".equals(f.assignee())),eq(7L));
        mvc.perform(get("/projects").with(user(principal)).param("status","COMPLETED"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("表示件数：0件 / 全4件")))
            .andExpect(content().string(containsString("条件に該当するプロジェクトはありません。")));
        mvc.perform(get("/projects").with(user(principal))).andExpect(status().isOk()).andExpect(content().string(containsString("プロジェクトが登録されていません。")));
    }
    @Test void nonexistentAssigneeIsBadRequestAndCanClear() throws Exception {
        when(tasks.filtered(any(),eq(7L))).thenThrow(new IllegalArgumentException("指定された担当者が見つかりません。担当者を選択し直してください。"));
        mvc.perform(get("/tasks").with(user(principal)).param("assignee","999"))
            .andExpect(status().isBadRequest()).andExpect(content().string(containsString("指定された担当者が見つかりません。")))
            .andExpect(content().string(containsString("href=\"/tasks\""))).andExpect(content().string(not(containsString("表示件数："))));
        verify(tasks,never()).total();
    }
    @Test void projectParametersValidateAndPreserveExistingStatusRules() throws Exception {
        String[][] bad={{"client",""},{"client","　 "},{"client","bad\nname"},{"client","😀".repeat(101)},
            {"manager",""},{"manager","0"},{"manager","-1"},{"manager","9223372036854775808"},{"manager","1 OR 1=1"}};
        for (String[] pair:bad) mvc.perform(get("/projects").with(user(principal)).param(pair[0],pair[1]))
            .andExpect(status().isBadRequest()).andExpect(content().string(containsString("絞り込み条件を確認")))
            .andExpect(content().string(containsString("href=\"/projects\"")))
            .andExpect(content().string(not(containsString("表示件数："))));
        mvc.perform(get("/projects").with(user(principal)).param("client","x","x")).andExpect(status().isBadRequest());
        mvc.perform(get("/projects").with(user(principal)).param("manager","me","me")).andExpect(status().isBadRequest());
        mvc.perform(get("/projects").with(user(principal)).param("status","IN_PROGRESS","IN_PROGRESS")).andExpect(status().isBadRequest());
        verify(projects,never()).filtered(any(),anyLong());
        mvc.perform(get("/projects").with(user(principal)).param("client","😀".repeat(100)).param("manager","me").param("completion","incomplete").param("ignored","x"))
            .andExpect(status().isOk());
        verify(projects).filtered(argThat(f -> f.client().codePointCount(0,f.client().length()) == 100 && "me".equals(f.manager()) && "incomplete".equals(f.completion())),eq(7L));
    }
    @Test void projectNonexistentManagerReturnsErrorAndRetainsClear() throws Exception {
        when(projects.filtered(any(),eq(7L))).thenThrow(new IllegalArgumentException("指定された担当者が見つかりません。担当者を選択し直してください。"));
        mvc.perform(get("/projects").with(user(principal)).param("manager","999"))
            .andExpect(status().isBadRequest()).andExpect(content().string(containsString("指定された担当者が見つかりません。")))
            .andExpect(content().string(containsString("href=\"/projects\""))).andExpect(content().string(not(containsString("表示件数："))));
        verify(projects,never()).total();
    }
    @Test void unauthenticatedCannotViewLists() throws Exception {
        mvc.perform(get("/projects")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/tasks")).andExpect(redirectedUrl("/login"));
    }
}
