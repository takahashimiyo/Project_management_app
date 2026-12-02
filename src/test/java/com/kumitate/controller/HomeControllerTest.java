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
        when(dashboardService.getDashboard()).thenReturn(new com.kumitate.service.DashboardService.Dashboard(empty, empty));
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
        when(dashboardService.getDashboard()).thenReturn(new com.kumitate.service.DashboardService.Dashboard(projects, tasks));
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
    @Test void loginNormalizesIdAndLogoutInvalidatesSession() throws Exception {
        String password = UUID.randomUUID().toString();
        User record = new User(); record.setId(1L); record.setUsername("member"); record.setName("<名前>"); record.setRole("ADMIN"); record.setPasswordHash(encoder.encode(password)); when(mapper.findById(1L)).thenReturn(record);
        when(users.loadUserByUsername("member")).thenReturn(new KumitateUser(record));
        MockHttpSession original = new MockHttpSession(); String previous = original.getId();
        var result = mvc.perform(post("/login").session(original).with(csrf()).param("username", " MEMBER ").param("password", password))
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
