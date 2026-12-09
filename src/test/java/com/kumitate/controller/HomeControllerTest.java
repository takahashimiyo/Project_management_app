package com.kumitate.controller;

import com.kumitate.config.SecurityConfig;
import com.kumitate.model.User;
import com.kumitate.mapper.UserMapper;
import com.kumitate.security.KumitateUser;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.clearInvocations;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@WebMvcTest(HomeController.class)
@Import(SecurityConfig.class)
class HomeControllerTest {
    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @MockitoBean UserDetailsService users;
    @MockitoBean UserMapper mapper;
    @MockitoBean com.kumitate.security.AccountRevisions revisions;
    @MockitoBean com.kumitate.service.DashboardService dashboardService;

    @org.junit.jupiter.api.BeforeEach void dashboardCounts() {
        var empty = new com.kumitate.dto.StatusCounts(0, 0, 0, 0);
        when(dashboardService.getDashboard(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString())).thenReturn(data(empty, empty));
    }

    private com.kumitate.dto.DashboardData data(com.kumitate.dto.StatusCounts projects, com.kumitate.dto.StatusCounts tasks) {
        var due = new com.kumitate.dto.DashboardData.DueCounts(0,0,0,0);
        return new com.kumitate.dto.DashboardData(java.time.LocalDate.of(2026,12,2), projects, tasks, due, due, java.util.List.of(), 0, java.util.List.of(), java.util.List.of(), java.util.List.of(), "all", "all");
    }

    private KumitateUser principal(String role) {
        User record = new User(); record.setId(1L); record.setUsername("member"); record.setName("<名前>"); record.setRole(role); record.setPasswordHash("unused"); when(mapper.findById(1L)).thenReturn(record);
        return new KumitateUser(record);
    }

    @Test void navigationAndAdminPathsRespectRoles() throws Exception {
        mvc.perform(get("/users")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/users/1/edit").with(user(principal("USER")))).andExpect(status().isForbidden());
        mvc.perform(get("/users").with(user(principal("USER")))).andExpect(status().isForbidden());
        mvc.perform(post("/users").with(user(principal("USER"))).with(csrf())).andExpect(status().isForbidden());
        // The controller is scheduled for Day 5: a 404 proves ADMIN passed the security filter.
        mvc.perform(get("/users").with(user(principal("ADMIN")))).andExpect(status().isNotFound());
        mvc.perform(get("/dashboard").with(user(principal("ADMIN"))))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("ユーザー管理")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("&lt;名前&gt;")));
        mvc.perform(get("/dashboard").with(user(principal("USER"))))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("ユーザー管理"))));
    }

    @Test void dashboardShowsCountsAndLinksForBothRoles() throws Exception {
        var projects = new com.kumitate.dto.StatusCounts(4, 1, 3, 0);
        var tasks = new com.kumitate.dto.StatusCounts(9, 3, 2, 4);
        when(dashboardService.getDashboard(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString())).thenReturn(data(projects, tasks));
        for (String role : new String[]{"ADMIN", "USER"}) {
            mvc.perform(get("/dashboard").with(user(principal(role))))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString(">9</strong>")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/projects\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/tasks\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ステータスの内訳")));
        }
    }

    @Test void loginAndProtectedResources() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
        mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/css/login.css")).andExpect(status().isOk());
        mvc.perform(post("/login")).andExpect(status().isForbidden());
        mvc.perform(post("/login").with(csrf().useInvalidToken())).andExpect(status().isForbidden());
        mvc.perform(post("/login").with(csrf()).param("username", "").param("password", ""))
            .andExpect(forwardedUrl("/login")).andExpect(request().attribute("usernameError", org.hamcrest.Matchers.notNullValue())).andExpect(request().attribute("passwordError", org.hamcrest.Matchers.notNullValue()));
    }
    @Test void listLinksCarryDashboardConditions() throws Exception {
        var empty=new com.kumitate.dto.StatusCounts(0,0,0,0);
        var due=new com.kumitate.dto.DashboardData.DueCounts(0,0,0,0);
        for (String selection : new String[]{"all","me","2"}) for (String tab : new String[]{"all","overdue","today","upcoming"}) {
            var data=new com.kumitate.dto.DashboardData(java.time.LocalDate.of(2026,12,2),empty,empty,due,due,java.util.List.of(),0,java.util.List.of(),java.util.List.of(),java.util.List.of(),tab,selection);
            when(dashboardService.getDashboard(1L,tab,selection)).thenReturn(data);
            String query="completion=incomplete&amp;"+(selection.equals("all") ? "" : "assignee="+selection+"&amp;")+"due="+(tab.equals("all") ? "through7" : tab);
            mvc.perform(get("/dashboard").with(user(principal("USER"))).param("assignee",selection).param("due",tab))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/tasks?"+query+"\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/tasks?completion=incomplete&amp;assignee=me\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/projects?completion=incomplete\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/projects?status=IN_PROGRESS\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/tasks?status=COMPLETED\"")));
        }
    }
    @Test void rejectsInvalidAndRepeatedDashboardConditions() throws Exception {
        var auth=user(principal("USER"));
        mvc.perform(get("/dashboard").with(auth).param("due","bad")).andExpect(status().isBadRequest());
        mvc.perform(get("/dashboard").with(auth).param("due","today","all")).andExpect(status().isBadRequest());
        mvc.perform(get("/dashboard").with(auth).param("assignee","1","2")).andExpect(status().isBadRequest());
        mvc.perform(get("/dashboard").with(auth).param("assignee","-1")).andExpect(status().isBadRequest());
    }
    @Test void authenticatedIdCannotBeOverriddenForEitherRole() throws Exception {
        for (String role : new String[]{"ADMIN","USER"}) {
            clearInvocations(dashboardService);
            mvc.perform(get("/dashboard").with(user(principal(role))).param("due","today").param("assignee","2").param("userId","999"))
                .andExpect(status().isOk()).andExpect(model().attributeExists("dashboard","currentDate","displayName","roleLabel","isAdmin"));
            verify(dashboardService).getDashboard(1L,"today","2");
        }
    }
    @Test void invalidValuesNeverCauseUnfilteredSearch() throws Exception {
        var auth=user(principal("USER")); clearInvocations(dashboardService);
        for (String value : new String[]{"0","-1","1 OR 1=1","999999999999999999999999",""})
            mvc.perform(get("/dashboard").with(auth).param("assignee",value)).andExpect(status().isBadRequest());
        verify(dashboardService,never()).getDashboard(org.mockito.ArgumentMatchers.anyLong(),org.mockito.ArgumentMatchers.anyString(),org.mockito.ArgumentMatchers.anyString());
        when(dashboardService.getDashboard(1L,"all","999")).thenThrow(new IllegalArgumentException());
        mvc.perform(get("/dashboard").with(auth).param("assignee","999")).andExpect(status().isBadRequest());
        verify(dashboardService,never()).getDashboard(1L,"all","all");
    }
    @Test void tabAndAssigneePersistAndDatesAreEscaped() throws Exception {
        var date=java.time.LocalDate.of(2026,12,2);
        var empty=new com.kumitate.dto.StatusCounts(0,0,0,0); var counts=new com.kumitate.dto.DashboardData.DueCounts(0,0,0,0);
        var yesterday=new com.kumitate.dto.DashboardData.ProjectRow(10L,"<過去>",1L,"担当",date.minusDays(1),"IN_PROGRESS",0,0);
        var today=new com.kumitate.dto.DashboardData.ProjectRow(11L,"当日",1L,"担当",date,"NOT_STARTED",0,0);
        var result=new com.kumitate.dto.DashboardData(date,empty,empty,counts,counts,java.util.List.of(),0,java.util.List.of(),java.util.List.of(yesterday,today),java.util.List.of(new com.kumitate.dto.DashboardData.UserOption(2L,"<同名>")),"today","2");
        when(dashboardService.getDashboard(1L,"today","2")).thenReturn(result);
        var response=mvc.perform(get("/dashboard").with(user(principal("USER"))).param("due","today").param("assignee","2"))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"due\" value=\"today\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("due=overdue&amp;assignee=2")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("&lt;同名&gt;")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("&lt;過去&gt;"))).andReturn().getResponse().getContentAsString();
        assertEquals(1, response.split("納期超過",-1).length-1 - 1); // one summary label and one overdue project
        assertFalse(response.contains("unused"));
    }
    @Test void emptyDashboardRendersAndModelContainsOnlyDisplayData() throws Exception {
        var result=mvc.perform(get("/dashboard").with(user(principal("USER"))))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("該当するタスクはありません")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("該当するプロジェクトはありません"))).andReturn();
        var model=result.getModelAndView().getModel();
        assertInstanceOf(com.kumitate.dto.DashboardData.class,model.get("dashboard"));
        assertFalse(model.values().stream().anyMatch(v->v instanceof User || v instanceof KumitateUser));
        var componentNames=java.util.Arrays.stream(com.kumitate.dto.DashboardData.UserOption.class.getRecordComponents()).map(java.lang.reflect.RecordComponent::getName).toList();
        assertEquals(java.util.List.of("id","name"),componentNames);
        assertFalse(result.getResponse().getContentAsString().contains("unused"));
    }
    @Test void dashboardProgressAndZeroGraphsUseRealValues() throws Exception {
        var date = java.time.LocalDate.of(2026, 12, 2);
        var empty = new com.kumitate.dto.StatusCounts(0, 0, 0, 0);
        var due = new com.kumitate.dto.DashboardData.DueCounts(0, 0, 0, 0);
        var row = new com.kumitate.dto.DashboardData.ProjectRow(10L, "案件", 1L, "担当", date, "IN_PROGRESS", 4, 2);
        when(dashboardService.getDashboard(1L, "all", "all")).thenReturn(new com.kumitate.dto.DashboardData(date, empty, empty, due, due, java.util.List.of(), 0, java.util.List.of(), java.util.List.of(row), java.util.List.of(), "all", "all"));
        var html = mvc.perform(get("/dashboard").with(user(principal("USER"))))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("50%")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("2/4件")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"progress-separator\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("width: 0.0%"))).andReturn().getResponse().getContentAsString();
        assertFalse(html.contains("NaN"));
        assertFalse(html.contains("Infinity"));
    }
    @Test void dashboardRendersRelativeDuePriorityAndAccessibleMenu() throws Exception {
        var date = java.time.LocalDate.of(2026, 12, 31);
        var counts = new com.kumitate.dto.StatusCounts(0, 0, 0, 0);
        var due = new com.kumitate.dto.DashboardData.DueCounts(1, 1, 0, 0);
        var task = new com.kumitate.dto.DashboardData.TaskRow(4L, "仕事", 3L, "案件", 1L, "担当", date.minusDays(1), "IN_PROGRESS", "HIGH");
        when(dashboardService.getDashboard(1L, "all", "all")).thenReturn(new com.kumitate.dto.DashboardData(date, counts, counts, due, due, java.util.List.of(task), 1, java.util.List.of(task), java.util.List.of(), java.util.List.of(), "all", "all"));
        mvc.perform(get("/dashboard").with(user(principal("USER"))))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("2026/12/30")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("1日超過")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("priority-high")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("aria-controls=\"main-navigation\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("aria-expanded=\"false\"")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("ユーザー管理"))));
    }
    @Test void dashboardProjectStatusesAndStatusLinksAreRendered() throws Exception {
        var date = java.time.LocalDate.of(2026, 12, 3);
        var counts = new com.kumitate.dto.StatusCounts(2, 1, 1, 0);
        var due = new com.kumitate.dto.DashboardData.DueCounts(0, 0, 0, 0);
        var pending = new com.kumitate.dto.DashboardData.ProjectRow(10L, "未着手案件", 1L, "担当", date, "NOT_STARTED", 0, 0);
        var active = new com.kumitate.dto.DashboardData.ProjectRow(11L, "進行案件", 1L, "担当", date, "IN_PROGRESS", 4, 2);
        when(dashboardService.getDashboard(1L, "all", "all")).thenReturn(new com.kumitate.dto.DashboardData(date, counts, counts, due, due, java.util.List.of(), 0, java.util.List.of(), java.util.List.of(pending, active), java.util.List.of(), "all", "all"));
        var html = mvc.perform(get("/dashboard").with(user(principal("USER"))))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"project-status\">未着手")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"project-status is-in-progress\">進行中")))
            .andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("class=\"dashboard-link\"><a href=\"/projects\">一覧へ ›</a>"));
        assertTrue(html.contains("class=\"dashboard-link\"><a href=\"/tasks\">一覧へ ›</a>"));
    }
    @Test void loginNormalizesIdAndLogoutInvalidatesSession() throws Exception {
        String password = UUID.randomUUID().toString();
        User record = new User(); record.setId(1L); record.setUsername("member"); record.setName("<名前>"); record.setRole("ADMIN"); record.setPasswordHash(encoder.encode(password)); when(mapper.findById(1L)).thenReturn(record);
        when(users.loadUserByUsername("member")).thenReturn(new KumitateUser(record));
        MockHttpSession original = new MockHttpSession(); String previous = original.getId();
        var result = mvc.perform(post("/login").session(original).with(request -> { request.setRequestedSessionId(previous); return request; }).with(csrf()).param("username", " MEMBER ").param("password", password))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/dashboard")).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotEquals(previous, session.getId());
        mvc.perform(get("/dashboard").session(session)).andExpect(status().isOk()).andExpect(model().attribute("displayName", "<名前>")).andExpect(model().attribute("roleLabel", "管理者"));
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        assertTrue(session.isInvalid());
    }
    @Test void wrongCredentialsUseSameFailure() throws Exception {
        String password = UUID.randomUUID().toString();
        User record = new User(); record.setUsername("member"); record.setName("名前"); record.setRole("USER"); record.setPasswordHash(encoder.encode(password));
        when(users.loadUserByUsername("missing")).thenThrow(new UsernameNotFoundException("not found"));
        when(users.loadUserByUsername("member")).thenReturn(new KumitateUser(record));
        mvc.perform(post("/login").with(csrf()).param("username", "missing").param("password", password)).andExpect(redirectedUrl("/login?error"));
        mvc.perform(post("/login").with(csrf()).param("username", "member").param("password", password + "x")).andExpect(redirectedUrl("/login?error"));
    }
}
