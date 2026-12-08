package com.kumitate;

import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_CONSTRAINT_TEST", matches="true")
class Day17CsvDatabaseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired WebApplicationContext context;
    @Autowired org.mybatis.spring.SqlSessionTemplate session;
    MockMvc mvc; KumitateUser actor; long uid;
    @BeforeEach void setup() {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES ('day17csv','同名担当','hash','USER')");
        uid=jdbc.queryForObject("SELECT id FROM users WHERE username='day17csv'",Long.class);
        jdbc.update("INSERT INTO projects(name,client_name,manager_id,start_date,due_date,status) VALUES ('D17後','D17顧客',?,'2099-01-01','2099-01-04','IN_PROGRESS'),('D17先','D17顧客',?,'2099-01-01','2099-01-03','IN_PROGRESS'),('D17対象外','D17顧客',?,'2099-01-01','2099-01-02','COMPLETED')",uid,uid,uid);
        long first=jdbc.queryForObject("SELECT id FROM projects WHERE name='D17先'",Long.class);
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status,priority,completed_at) VALUES (?,'D17タスク後',?,'2099-01-01','2099-01-03','IN_PROGRESS',NULL,NULL),(?,'D17タスク先',?,'2099-01-01','2099-01-02','COMPLETED','HIGH','2099-01-02 12:00:00')",first,uid,first,uid);
        User u=new User(); u.setId(uid); u.setUsername("day17csv"); u.setName("同名担当"); u.setPasswordHash("hash"); u.setRole("USER"); actor=new KumitateUser(u);
        session.clearCache(); mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    @Test void projectAndTaskExportsUseExistingQueriesAndNeverWrite() throws Exception {
        var usersBefore = jdbc.queryForList("SELECT * FROM users ORDER BY id");
        var projectsBefore = jdbc.queryForList("SELECT * FROM projects ORDER BY id");
        var tasksBefore = jdbc.queryForList("SELECT * FROM tasks ORDER BY id");
        long beforeProjects=jdbc.queryForObject("SELECT COUNT(*) FROM projects",Long.class);
        long beforeTasks=jdbc.queryForObject("SELECT COUNT(*) FROM tasks",Long.class);
        String projects = new String(mvc.perform(get("/projects/export").with(user(actor)).param("client","D17顧客").param("manager","me").param("completion","incomplete"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray(),StandardCharsets.UTF_8);
        assertTrue(projects.indexOf("D17先") < projects.indexOf("D17後")); assertFalse(projects.contains("D17対象外"));
        assertTrue(projects.contains("\"D17顧客\",\"同名担当\",\"2099/01/01\",\"2099/01/03\",\"進行中\",\"50%\""));
        assertTrue(projects.contains("\"2099/01/04\",\"進行中\",\"0%\""));
        String tasks = new String(mvc.perform(get("/tasks/export").with(user(actor)).param("assignee","me"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray(),StandardCharsets.UTF_8);
        assertTrue(tasks.indexOf("D17タスク先") < tasks.indexOf("D17タスク後"));
        assertTrue(tasks.contains("\"D17タスク後\",\"D17先\",\"同名担当\",\"2099/01/01\",\"2099/01/03\",\"進行中\",\"中\""));
        assertFalse(tasks.contains("day17csv")); assertFalse(tasks.contains("hash"));
        assertEquals(beforeProjects,jdbc.queryForObject("SELECT COUNT(*) FROM projects",Long.class));
        assertEquals(beforeTasks,jdbc.queryForObject("SELECT COUNT(*) FROM tasks",Long.class));
        assertNull(jdbc.queryForObject("SELECT priority FROM tasks WHERE name='D17タスク後'",String.class));
        mvc.perform(get("/tasks/export").with(user(actor)).param("assignee","9223372036854775807")).andExpect(status().isBadRequest());
        assertTrue(usersBefore.equals(jdbc.queryForList("SELECT * FROM users ORDER BY id")), "users changed after export");
        assertTrue(projectsBefore.equals(jdbc.queryForList("SELECT * FROM projects ORDER BY id")), "projects changed after export");
        assertTrue(tasksBefore.equals(jdbc.queryForList("SELECT * FROM tasks ORDER BY id")), "tasks changed after export");
    }
}
