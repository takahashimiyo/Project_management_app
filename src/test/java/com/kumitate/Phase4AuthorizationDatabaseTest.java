package com.kumitate;

import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Authorization requests use CSRF tokens; fixture writes are rolled back in the isolated DB. */
@SpringBootTest @Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_ISOLATED_CACHE_TEST", matches="true")
class Phase4AuthorizationDatabaseTest {
    @Autowired WebApplicationContext context;
    @Autowired UserMapper users;
    @Autowired JdbcTemplate jdbc;

    private User fixture(String role) {
        var u = new User();
        u.setUsername("p4auth_" + UUID.randomUUID().toString().replace("-", ""));
        u.setName("権限検証"); u.setRole(role); u.setPasswordHash("test-fixture-hash");
        users.insert(u); return u;
    }

    @Test void roleMatrixAndRejectedWritesKeepFixtureData() throws Exception {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        var admin = fixture("ADMIN"); var staff = fixture("USER");
        var a = user(new KumitateUser(admin)); var u = user(new KumitateUser(staff));
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String project = mvc.perform(post("/projects").with(a).with(csrf()).param("name", "権限検証案件")
            .param("managerId", admin.getId().toString()).param("startDate", "2026-01-01")
            .param("dueDate", "2027-12-31").param("status", "NOT_STARTED"))
            .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        String projectId = project.substring(project.lastIndexOf('/') + 1);
        String task = mvc.perform(post("/tasks").with(u).with(csrf()).param("priority","MEDIUM").param("projectId", projectId)
            .param("name", "権限検証タスク").param("assigneeId", staff.getId().toString())
            .param("startDate", "2026-12-01").param("dueDate", "2026-12-31").param("status", "NOT_STARTED"))
            .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        String targetUser = "/users/" + staff.getId();
        String[] shared = {"/dashboard", "/projects", project, project + "/schedule", "/tasks", "/tasks/new", task, task + "/edit"};
        for (String path : shared) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection());
            mvc.perform(get(path).with(a)).andExpect(status().isOk());
            mvc.perform(get(path).with(u)).andExpect(status().isOk());
        }
        String[] restricted = {"/projects/new", project + "/edit", "/users", "/users/new", targetUser,
            targetUser + "/edit", targetUser + "/password"};
        for (String path : restricted) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection());
            mvc.perform(get(path).with(a)).andExpect(status().isOk());
            mvc.perform(get(path).with(u)).andExpect(status().isForbidden());
        }
        String[] writes = {"/projects", project + "/edit", project + "/delete", task + "/delete",
            "/users", targetUser + "/update", targetUser + "/delete", targetUser + "/password"};
        for (String path : writes) {
            mvc.perform(post(path).with(csrf())).andExpect(status().is3xxRedirection());
            mvc.perform(post(path).with(u).with(csrf())).andExpect(status().isForbidden());
        }
        mvc.perform(post(project + "/delete").with(a)).andExpect(status().isForbidden());
        mvc.perform(post(project + "/delete").with(a).with(csrf().useInvalidToken())).andExpect(status().isForbidden());
        assertEquals("権限検証案件", jdbc.queryForObject("SELECT name FROM projects WHERE id=?", String.class, Long.valueOf(projectId)));
        assertEquals("権限検証タスク", jdbc.queryForObject("SELECT name FROM tasks WHERE id=?", String.class,
            Long.valueOf(task.substring(task.lastIndexOf('/') + 1))));
        assertNotNull(users.findById(staff.getId()));
        mvc.perform(post(task + "/update").with(u).with(csrf()).param("priority","MEDIUM").param("projectId", projectId)
            .param("name", "一般ユーザー更新").param("assigneeId", staff.getId().toString())
            .param("startDate", "2026-12-01").param("dueDate", "2026-12-31").param("status", "IN_PROGRESS"))
            .andExpect(redirectedUrl(task));
        assertEquals("一般ユーザー更新", jdbc.queryForObject("SELECT name FROM tasks WHERE id=?", String.class,
            Long.valueOf(task.substring(task.lastIndexOf('/') + 1))));
    }
}
