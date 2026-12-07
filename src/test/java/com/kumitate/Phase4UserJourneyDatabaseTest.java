package com.kumitate;

import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Committed requests exercise session revocation. Only this test's UUID-tagged fixtures are cleaned up. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named="KUMITATE_ISOLATED_CACHE_TEST", matches="true")
class Phase4UserJourneyDatabaseTest {
    @Autowired WebApplicationContext context;
    @Autowired UserMapper users;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @LocalServerPort int port;

    private MockHttpSession login(MockMvc mvc, String username, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf()).param("username", username).param("password", password))
            .andExpect(redirectedUrl("/dashboard")).andReturn().getRequest().getSession(false);
    }
    private java.util.List<?> snapshot() {
        return java.util.List.of(jdbc.queryForList("SELECT * FROM users ORDER BY id"),
            jdbc.queryForList("SELECT * FROM projects ORDER BY id"),
            jdbc.queryForList("SELECT * FROM tasks ORDER BY id"));
    }
    private void rejectedWithoutChanges(MockMvc mvc, MockHttpServletRequestBuilder request, ResultMatcher expected) throws Exception {
        var before = snapshot();
        mvc.perform(request).andExpect(expected);
        // This test has no surrounding test transaction: the comparison uses a fresh DB connection
        // after the controller/service request has returned and any service transaction has ended.
        assertTrue(before.equals(snapshot()), "business tables changed after a rejected request");
    }
    @Test void localHttpSessionCookieAndCacheHeaders() throws Exception {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        var client = java.net.http.HttpClient.newHttpClient();
        var response = client.send(java.net.http.HttpRequest.newBuilder(
            java.net.URI.create("http://127.0.0.1:" + port + "/login")).GET().build(),
            java.net.http.HttpResponse.BodyHandlers.discarding());
        assertEquals(200, response.statusCode());
        var cookie = response.headers().allValues("set-cookie").stream()
            .filter(value -> value.startsWith("JSESSIONID=")).findFirst().orElseThrow();
        assertTrue(cookie.toLowerCase(java.util.Locale.ROOT).contains("httponly"));
        assertTrue(cookie.toLowerCase(java.util.Locale.ROOT).contains("samesite=lax"));
        assertTrue(response.headers().firstValue("cache-control").orElse("").contains("no-store"));
    }

    @Test void rejectTaskProjectReassignmentWithoutPersistedChanges() throws Exception {
        // No enclosing test transaction: each request commits or rolls back before the snapshots.
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        String tag = UUID.randomUUID().toString().replace("-", "");
        String username = "p4r15_" + tag, projectA = "p4r15a_" + tag, projectB = "p4r15b_" + tag;
        String taskName = "p4r15task_" + tag, password = UUID.randomUUID().toString();
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        try {
            User admin = new User(); admin.setUsername(username); admin.setName("検証管理者");
            admin.setRole("ADMIN"); admin.setPasswordHash(encoder.encode(password)); users.insert(admin);
            var session = login(mvc, username, password);
            var today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
            String start = today.minusDays(1).toString(), end = today.plusDays(10).toString();
            String[] paths = new String[2]; String[] names = {projectA, projectB};
            for (int i = 0; i < names.length; i++) {
                paths[i] = mvc.perform(post("/projects").session(session).with(csrf()).param("name", names[i])
                    .param("managerId", admin.getId().toString()).param("startDate", start).param("dueDate", end)
                    .param("status", "IN_PROGRESS")).andExpect(status().is3xxRedirection())
                    .andReturn().getResponse().getRedirectedUrl();
                assertNotNull(paths[i]);
            }
            long a = Long.parseLong(paths[0].substring(paths[0].lastIndexOf('/') + 1));
            long b = Long.parseLong(paths[1].substring(paths[1].lastIndexOf('/') + 1));
            assertNotEquals(a, b);
            String taskPath = mvc.perform(post("/tasks").session(session).with(csrf())
                .param("priority","MEDIUM").param("projectId", Long.toString(a)).param("name", taskName).param("assigneeId", admin.getId().toString())
                .param("startDate", start).param("dueDate", end).param("status", "IN_PROGRESS").param("description", "検証"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
            assertNotNull(taskPath);
            long taskId = Long.parseLong(taskPath.substring(taskPath.lastIndexOf('/') + 1));
            mvc.perform(post(taskPath + "/update").session(session).with(csrf())
                .param("priority","MEDIUM").param("projectId", Long.toString(a)).param("name", taskName).param("assigneeId", admin.getId().toString())
                .param("startDate", start).param("dueDate", end).param("status", "IN_PROGRESS").param("description", "正常編集"))
                .andExpect(redirectedUrl(taskPath));
            var before = snapshot();
            var taskBefore = jdbc.queryForMap("SELECT * FROM tasks WHERE id=?", taskId);
            var countsBefore = jdbc.queryForList("SELECT project_id, status, COUNT(*) AS count FROM tasks WHERE project_id IN (?,?) GROUP BY project_id,status ORDER BY project_id,status", a, b);
            assertEquals(a, ((Number) taskBefore.get("project_id")).longValue());
            var result = mvc.perform(post(taskPath + "/update").session(session).with(csrf())
                .param("priority","MEDIUM").param("projectId", Long.toString(b)).param("name", taskName).param("assigneeId", admin.getId().toString())
                .param("startDate", start).param("dueDate", end).param("status", "IN_PROGRESS").param("description", "正常編集"))
                .andExpect(status().isOk()).andExpect(view().name("tasks/form"))
                .andExpect(content().string(containsString("プロジェクトは登録後に変更できません。")))
                .andReturn();
            var errors = (org.springframework.validation.BindingResult) result.getModelAndView().getModel()
                .get(org.springframework.validation.BindingResult.MODEL_KEY_PREFIX + "taskForm");
            assertNotNull(errors); assertEquals(0, errors.getFieldErrorCount()); assertEquals(1, errors.getGlobalErrorCount());
            assertEquals("プロジェクトは登録後に変更できません。", errors.getGlobalError().getDefaultMessage());
            assertTrue(before.equals(snapshot()), "business tables changed after rejected reassignment");
            assertTrue(taskBefore.equals(jdbc.queryForMap("SELECT * FROM tasks WHERE id=?", taskId)));
            assertTrue(countsBefore.equals(jdbc.queryForList("SELECT project_id, status, COUNT(*) AS count FROM tasks WHERE project_id IN (?,?) GROUP BY project_id,status ORDER BY project_id,status", a, b)));
            assertEquals(a, jdbc.queryForObject("SELECT project_id FROM tasks WHERE id=?", Long.class, taskId));
        } finally {
            // Only delete this test's uniquely named fixtures from the checked isolated DB.
            jdbc.update("DELETE FROM tasks WHERE name=? AND project_id IN (SELECT id FROM projects WHERE name IN (?,?))", taskName, projectA, projectB);
            jdbc.update("DELETE FROM projects WHERE name IN (?,?)", projectA, projectB);
            jdbc.update("DELETE FROM users WHERE username=?", username);
        }
    }

    @Test void committedUserJourneyAndSessionRevocation() throws Exception {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        String tag = UUID.randomUUID().toString().replace("-", "");
        String adminName = "p4a_" + tag, staffName = "p4u_" + tag;
        String projectName = "p4project_" + tag, taskName = "p4task_" + tag;
        String oldPassword = UUID.randomUUID().toString(), newPassword = UUID.randomUUID().toString();
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        try {
            User admin = new User(); admin.setUsername(adminName); admin.setName("検証管理者");
            admin.setRole("ADMIN"); admin.setPasswordHash(encoder.encode(oldPassword)); users.insert(admin);
            MockHttpSession adminSession = login(mvc, adminName, oldPassword);
            String userPath = mvc.perform(post("/users").session(adminSession).with(csrf())
                .param("username", staffName).param("name", "検証担当").param("role", "USER")
                .param("password", oldPassword).param("passwordConfirmation", oldPassword))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
            assertNotNull(userPath); long staffId = Long.parseLong(userPath.substring(userPath.lastIndexOf('/') + 1));
            mvc.perform(get("/users").session(adminSession)).andExpect(content().string(containsString(staffName)));
            mvc.perform(get(userPath).session(adminSession)).andExpect(content().string(containsString("検証担当")));
            MockHttpSession oldSession = login(mvc, staffName, oldPassword);
            LocalDate today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
            String start = today.minusDays(1).toString(), end = today.plusDays(10).toString();
            String project = mvc.perform(post("/projects").session(adminSession).with(csrf()).param("name", projectName)
                .param("managerId", Long.toString(staffId)).param("startDate", start).param("dueDate", end)
                .param("status", "IN_PROGRESS")).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
            String projectId = project.substring(project.lastIndexOf('/') + 1);
            String task = mvc.perform(post("/tasks").session(adminSession).with(csrf()).param("name", taskName)
                .param("priority","MEDIUM").param("projectId", projectId).param("assigneeId", Long.toString(staffId)).param("startDate", start)
                .param("dueDate", today.toString()).param("status", "NOT_STARTED"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
            mvc.perform(get("/dashboard").session(oldSession)).andExpect(status().isOk())
                .andExpect(content().string(containsString(taskName)));
            mvc.perform(get("/tasks").session(oldSession).param("assignee", "me").param("due", "today"))
                .andExpect(status().isOk()).andExpect(content().string(containsString(taskName)));
            mvc.perform(post(userPath + "/update").session(adminSession).with(csrf()).param("username", staffName)
                .param("name", "検証担当変更").param("role", "USER")).andExpect(redirectedUrl(userPath));
            mvc.perform(get(project).session(adminSession)).andExpect(content().string(containsString("検証担当変更")));
            rejectedWithoutChanges(mvc, post("/users").session(adminSession).with(csrf()).param("username", staffName)
                .param("name", "重複検証").param("role", "USER").param("password", oldPassword)
                .param("passwordConfirmation", oldPassword), model().hasErrors());
            rejectedWithoutChanges(mvc, post(userPath + "/update").session(adminSession).with(csrf()).param("username", adminName)
                .param("name", "重複検証").param("role", "USER"), model().hasErrors());
            assertEquals(staffName, users.findById(staffId).getUsername());
            var userBefore = jdbc.queryForMap("SELECT * FROM users WHERE id=?", staffId);
            var projectBefore = jdbc.queryForMap("SELECT * FROM projects WHERE id=?", Long.valueOf(projectId));
            long taskId = Long.parseLong(task.substring(task.lastIndexOf('/') + 1));
            var taskBefore = jdbc.queryForMap("SELECT * FROM tasks WHERE id=?", taskId);
            String target = Long.toString(staffId);
            rejectedWithoutChanges(mvc, post("/tasks").with(csrf()).param("priority","MEDIUM").param("projectId", projectId)
                .param("name", taskName).param("assigneeId", target).param("startDate", start)
                .param("dueDate", end).param("status", "NOT_STARTED"), status().is3xxRedirection());
            rejectedWithoutChanges(mvc, post(task + "/update").with(csrf()).param("priority","MEDIUM").param("projectId", projectId)
                .param("name", "未認証更新").param("assigneeId", target).param("startDate", start)
                .param("dueDate", end).param("status", "IN_PROGRESS"), status().is3xxRedirection());
            rejectedWithoutChanges(mvc, post(project + "/delete").session(oldSession).with(csrf()), status().isForbidden());
            rejectedWithoutChanges(mvc, post(task + "/delete").session(oldSession).with(csrf()), status().isForbidden());
            rejectedWithoutChanges(mvc, post(project + "/delete").session(adminSession), status().isForbidden());
            rejectedWithoutChanges(mvc, post(project + "/delete").session(adminSession).with(csrf().useInvalidToken()), status().isForbidden());
            rejectedWithoutChanges(mvc, post("/projects").session(adminSession).with(csrf())
                .param("name", "").param("managerId", target).param("startDate", start).param("dueDate", end)
                .param("status", "NOT_STARTED"), model().hasErrors());
            rejectedWithoutChanges(mvc, post(project + "/edit").session(adminSession).with(csrf())
                .param("name", projectName).param("managerId", target).param("startDate", end).param("dueDate", start)
                .param("status", "IN_PROGRESS"), model().hasErrors());
            rejectedWithoutChanges(mvc, post(project + "/edit").session(adminSession).with(csrf())
                .param("name", projectName).param("managerId", "9223372036854775807").param("startDate", start)
                .param("dueDate", end).param("status", "IN_PROGRESS"), model().hasErrors());
            rejectedWithoutChanges(mvc, post(project + "/edit").session(adminSession).with(csrf())
                .param("name", projectName).param("managerId", target).param("startDate", today.plusDays(1).toString())
                .param("dueDate", end).param("status", "IN_PROGRESS"), model().hasErrors());
            rejectedWithoutChanges(mvc, post(project + "/edit").session(adminSession).with(csrf())
                .param("name", projectName).param("managerId", target).param("startDate", start).param("dueDate", end)
                .param("status", "COMPLETED"), model().hasErrors());
            rejectedWithoutChanges(mvc, post(project + "/delete").session(adminSession).with(csrf()), flash().attributeExists("error"));
            for (String[] bad : new String[][] {
                {"", projectId, target, start, end},
                {"invalid", projectId, target, end, start},
                {"invalid", projectId, target, today.minusDays(2).toString(), end},
                {"invalid", projectId, "9223372036854775807", start, end},
                {"invalid", "9223372036854775807", target, start, end}
            }) {
                rejectedWithoutChanges(mvc, post("/tasks").session(adminSession).with(csrf())
                    .param("name", bad[0]).param("priority","MEDIUM").param("projectId", bad[1]).param("assigneeId", bad[2])
                    .param("startDate", bad[3]).param("dueDate", bad[4]).param("status", "NOT_STARTED"), model().hasErrors());
            }
            rejectedWithoutChanges(mvc, post(task + "/update").session(adminSession).with(csrf())
                .param("name", taskName).param("priority","MEDIUM").param("projectId", projectId).param("assigneeId", target)
                .param("startDate", today.minusDays(2).toString()).param("dueDate", end)
                .param("status", "IN_PROGRESS"), model().hasErrors());
            rejectedWithoutChanges(mvc, post("/users/" + admin.getId() + "/delete").session(adminSession).with(csrf()),
                flash().attributeExists("error"));
            rejectedWithoutChanges(mvc, get("/tasks").session(adminSession).param("assignee", "1 OR 1=1"), status().isBadRequest());
            rejectedWithoutChanges(mvc, get("/projects/9223372036854775807").session(adminSession), status().isNotFound());
            rejectedWithoutChanges(mvc, post(userPath + "/delete").session(adminSession).with(csrf()), flash().attributeExists("error"));
            assertTrue(userBefore.equals(jdbc.queryForMap("SELECT * FROM users WHERE id=?", staffId)));
            assertTrue(projectBefore.equals(jdbc.queryForMap("SELECT * FROM projects WHERE id=?", Long.valueOf(projectId))));
            assertTrue(taskBefore.equals(jdbc.queryForMap("SELECT * FROM tasks WHERE id=?", taskId)));
            mvc.perform(post(userPath + "/password").session(adminSession).with(csrf())
                .param("newPassword", newPassword).param("confirmation", newPassword)).andExpect(redirectedUrl(userPath));
            mvc.perform(get("/dashboard").session(oldSession)).andExpect(redirectedUrl("/login?expired"));
            mvc.perform(post("/login").with(csrf()).param("username", staffName).param("password", oldPassword))
                .andExpect(redirectedUrl("/login?error"));
            MockHttpSession newSession = login(mvc, staffName, newPassword);
            mvc.perform(get("/dashboard").session(newSession)).andExpect(status().isOk());
            mvc.perform(post(task + "/update").session(adminSession).with(csrf()).param("name", taskName)
                .param("priority","MEDIUM").param("projectId", projectId).param("assigneeId", target).param("startDate", start)
                .param("dueDate", today.toString()).param("status", "COMPLETED")).andExpect(redirectedUrl(task));
            mvc.perform(post(project + "/edit").session(adminSession).with(csrf()).param("name", projectName)
                .param("managerId", target).param("startDate", start).param("dueDate", end)
                .param("status", "COMPLETED")).andExpect(redirectedUrl(project));
            rejectedWithoutChanges(mvc, post(task + "/update").session(adminSession).with(csrf()).param("name", taskName)
                .param("priority","MEDIUM").param("projectId", projectId).param("assigneeId", target).param("startDate", start)
                .param("dueDate", today.toString()).param("status", "IN_PROGRESS"), model().hasErrors());
            rejectedWithoutChanges(mvc, post("/tasks").session(adminSession).with(csrf()).param("name", "禁止登録")
                .param("priority","MEDIUM").param("projectId", projectId).param("assigneeId", target).param("startDate", start)
                .param("dueDate", today.toString()).param("status", "NOT_STARTED"), model().hasErrors());
            rejectedWithoutChanges(mvc, post(task + "/delete").session(adminSession).with(csrf()), flash().attributeExists("error"));
            mvc.perform(post(project + "/edit").session(adminSession).with(csrf()).param("name", projectName)
                .param("managerId", target).param("startDate", start).param("dueDate", end)
                .param("status", "IN_PROGRESS")).andExpect(redirectedUrl(project));
            mvc.perform(post(task + "/delete").session(adminSession).with(csrf())).andExpect(redirectedUrl("/tasks"));
            mvc.perform(post(project + "/delete").session(adminSession).with(csrf())).andExpect(redirectedUrl("/projects"));
            mvc.perform(post(userPath + "/delete").session(adminSession).with(csrf())).andExpect(redirectedUrl("/users"));
            assertNull(users.findById(staffId));
            mvc.perform(post("/login").with(csrf()).param("username", staffName).param("password", newPassword))
                .andExpect(redirectedUrl("/login?error"));
            mvc.perform(get("/tasks/new").session(adminSession)).andExpect(content().string(not(containsString("検証担当変更"))));
        } finally {
            // Restrict cleanup to uniquely named data created by this test; never clear tables or reset IDs.
            jdbc.update("DELETE FROM tasks WHERE name=? AND project_id IN (SELECT id FROM projects WHERE name=?)", taskName, projectName);
            jdbc.update("DELETE FROM projects WHERE name=?", projectName);
            jdbc.update("DELETE FROM users WHERE username IN (?, ?)", staffName, adminName);
        }
    }
}
