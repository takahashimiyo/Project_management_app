package com.kumitate;

import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import java.io.ByteArrayInputStream;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_CONSTRAINT_TEST", matches="true")
class Day18ExcelDatabaseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired WebApplicationContext context;
    @Autowired org.mybatis.spring.SqlSessionTemplate session;
    @Test void filtersOrderingDefaultsAndAllRowsRemainUnchanged() throws Exception {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES ('day18excel','担当','hash','USER')");
        long uid = jdbc.queryForObject("SELECT id FROM users WHERE username='day18excel'", Long.class);
        jdbc.update("INSERT INTO projects(name,client_name,manager_id,start_date,due_date,status) VALUES ('後','D18顧客',?,'2099-01-01','2099-01-04','IN_PROGRESS'),('先','D18顧客',?,'2099-01-01','2099-01-03','IN_PROGRESS'),('対象外','D18顧客',?,'2099-01-01','2099-01-02','COMPLETED')", uid,uid,uid);
        long projectId = jdbc.queryForObject("SELECT id FROM projects WHERE name='先' AND client_name='D18顧客'", Long.class);
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status,priority,completed_at) VALUES (?,'後タスク',?,'2099-01-01','2099-01-03','IN_PROGRESS',NULL,NULL),(?,'先タスク',?,'2099-01-01','2099-01-02','COMPLETED','HIGH','2099-01-02 12:00:00')",projectId,uid,projectId,uid);
        User u = new User(); u.setId(uid); u.setUsername("day18excel"); u.setName("担当"); u.setPasswordHash("hash"); u.setRole("USER");
        var actor = new KumitateUser(u); session.clearCache();
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var usersBefore = jdbc.queryForList("SELECT * FROM users ORDER BY id");
        var projectsBefore = jdbc.queryForList("SELECT * FROM projects ORDER BY id");
        var tasksBefore = jdbc.queryForList("SELECT * FROM tasks ORDER BY id");
        var response = mvc.perform(get("/projects/export.xlsx").with(user(actor)).param("client","D18顧客").param("manager","me").param("completion","incomplete")).andExpect(status().isOk()).andReturn().getResponse();
        try (var wb = new XSSFWorkbook(new ByteArrayInputStream(response.getContentAsByteArray()))) {
            var sheet = wb.getSheetAt(0); assertEquals(3, sheet.getPhysicalNumberOfRows());
            assertEquals("先", sheet.getRow(1).getCell(0).getStringCellValue()); assertEquals(0.5, sheet.getRow(1).getCell(6).getNumericCellValue());
            assertEquals("後", sheet.getRow(2).getCell(0).getStringCellValue()); assertEquals(0.0, sheet.getRow(2).getCell(6).getNumericCellValue());
        }
        response = mvc.perform(get("/tasks/export.xlsx").with(user(actor)).param("assignee","me")).andExpect(status().isOk()).andReturn().getResponse();
        try (var wb = new XSSFWorkbook(new ByteArrayInputStream(response.getContentAsByteArray()))) {
            var sheet = wb.getSheetAt(0); assertEquals(3, sheet.getPhysicalNumberOfRows());
            assertEquals("先タスク", sheet.getRow(1).getCell(0).getStringCellValue());
            assertEquals("後タスク", sheet.getRow(2).getCell(0).getStringCellValue()); assertEquals("中", sheet.getRow(2).getCell(6).getStringCellValue());
        }
        mvc.perform(get("/tasks/export.xlsx").with(user(actor)).param("assignee","9223372036854775807")).andExpect(status().isBadRequest());
        assertEquals(usersBefore, jdbc.queryForList("SELECT * FROM users ORDER BY id"));
        assertEquals(projectsBefore, jdbc.queryForList("SELECT * FROM projects ORDER BY id"));
        assertEquals(tasksBefore, jdbc.queryForList("SELECT * FROM tasks ORDER BY id"));
    }
}
