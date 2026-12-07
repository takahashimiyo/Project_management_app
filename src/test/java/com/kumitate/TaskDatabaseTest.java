package com.kumitate;

import com.kumitate.mapper.UserMapper;
import com.kumitate.mapper.TaskMapper;
import com.kumitate.security.KumitateUser;
import com.kumitate.model.User;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.format.DateTimeFormatter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest @Transactional @EnabledIfEnvironmentVariable(named="KUMITATE_DB_TEST",matches="true")
class TaskDatabaseTest {
    @Autowired WebApplicationContext context; @Autowired UserMapper users; @Autowired TaskMapper tasks; @Autowired JdbcTemplate jdbc;
    private com.kumitate.dto.DashboardData dashboard(org.springframework.test.web.servlet.MockMvc mvc, org.springframework.test.web.servlet.request.RequestPostProcessor auth) throws Exception {
        return (com.kumitate.dto.DashboardData) mvc.perform(get("/dashboard").with(auth)).andExpect(status().isOk()).andReturn().getModelAndView().getModel().get("dashboard");
    }
    private User fixtureUser(String name, String role) {
        var u = new User(); u.setUsername("d12_" + UUID.randomUUID().toString().replace("-", ""));
        u.setName(name); u.setRole(role); u.setPasswordHash("test-fixture-hash"); users.insert(u); return u;
    }
    @Test void changingAssigneeRefreshesGanttWithoutChangingBar() throws Exception {
        var admin=fixtureUser("検証管理者", "ADMIN"); var a=fixtureUser("担当者テスト甲", "USER"); var b=fixtureUser("担当者テスト乙", "USER");
        var auth=user(new KumitateUser(admin)); var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String project=mvc.perform(post("/projects").with(auth).with(csrf()).param("name","担当変更検証")
            .param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2027-04-01")
            .param("status","NOT_STARTED")).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        String projectId=project.substring(project.lastIndexOf('/')+1);
        String path=mvc.perform(post("/tasks").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId)
            .param("name","担当変更タスク").param("assigneeId",a.getId().toString()).param("startDate","2027-02-27")
            .param("dueDate","2027-03-02").param("status","IN_PROGRESS")).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        long taskId=Long.parseLong(path.substring(path.lastIndexOf('/')+1));
        String before=mvc.perform(get(project).param("tab","gantt").with(auth)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(before.contains("担当者テスト甲")); assertTrue(before.contains("left:calc(88 * 42px);width:calc(4 * 42px)"));
        mvc.perform(post(path+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId)
            .param("name","担当変更タスク").param("assigneeId",b.getId().toString()).param("startDate","2027-02-27")
            .param("dueDate","2027-03-02").param("status","IN_PROGRESS")).andExpect(redirectedUrl(path));
        assertEquals(b.getId(), jdbc.queryForObject("SELECT assignee_id FROM tasks WHERE id=?", Long.class, taskId));
        var saved=tasks.findById(taskId); assertEquals("IN_PROGRESS", saved.getStatus());
        assertEquals(java.time.LocalDate.parse("2027-02-27"), saved.getStartDate()); assertEquals(java.time.LocalDate.parse("2027-03-02"), saved.getDueDate());
        String after=mvc.perform(get(project).param("tab","gantt").with(auth)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(after.contains("担当者テスト乙")); assertFalse(after.contains("担当者テスト甲"));
        assertTrue(after.contains("left:calc(88 * 42px);width:calc(4 * 42px)")); assertTrue(after.contains("gantt-bar IN_PROGRESS"));
    }
    @Test void taskCrudRefreshesGantt() throws Exception {
        var admin=users.findByUsername("admin"); var auth=user(new KumitateUser(admin)); var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var initial=dashboard(mvc,auth);
        String p=mvc.perform(post("/projects").with(auth).with(csrf()).param("name","Day12連動検証").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2027-04-01").param("status","NOT_STARTED")).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertEquals(initial.projects().total()+1,dashboard(mvc,auth).projects().total());
        String id=p.substring(p.lastIndexOf('/')+1);
        String path=mvc.perform(post("/tasks").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",id).param("name","登録タスク").param("assigneeId",admin.getId().toString()).param("startDate","2027-02-27").param("dueDate","2027-03-02").param("status","NOT_STARTED")).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertEquals(initial.tasks().notStarted()+1,dashboard(mvc,auth).tasks().notStarted());
        mvc.perform(get(p).param("tab","gantt").with(auth)).andExpect(status().isOk()).andExpect(content().string(containsString("登録タスク"))).andExpect(content().string(containsString("left:calc(88 * 42px);width:calc(4 * 42px)"))).andExpect(content().string(containsString("未着手 1件")));
        mvc.perform(post(path+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",id).param("name","変更タスク").param("assigneeId",admin.getId().toString()).param("startDate","2027-03-01").param("dueDate","2027-03-03").param("status","COMPLETED")).andExpect(redirectedUrl(path));
        assertEquals(initial.tasks().completed()+1,dashboard(mvc,auth).tasks().completed());
        mvc.perform(get(p).param("tab","gantt").with(auth)).andExpect(content().string(containsString("変更タスク"))).andExpect(content().string(containsString("left:calc(90 * 42px);width:calc(3 * 42px)"))).andExpect(content().string(containsString("完了 1件"))).andExpect(content().string(containsString("進捗率 100%")));
        mvc.perform(post(path+"/delete").with(auth).with(csrf())).andExpect(redirectedUrl("/tasks"));
        assertEquals(initial.tasks(),dashboard(mvc,auth).tasks());
        mvc.perform(get(p).param("tab","gantt").with(auth)).andExpect(content().string(containsString("関連タスクはありません。"))).andExpect(content().string(containsString("進捗率 0%")));
        mvc.perform(post(p+"/edit").with(auth).with(csrf()).param("name","Day12連動検証").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2027-05-01").param("status","NOT_STARTED")).andExpect(redirectedUrl(p));
        mvc.perform(get(p+"/schedule").with(auth)).andExpect(content().string(containsString("--days:152")));
    }
    @Test void editDeleteAndProgressAreRolledBack() throws Exception {
        var admin=users.findByUsername("admin"); var auth=user(new KumitateUser(admin)); var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String p=mvc.perform(post("/projects").with(auth).with(csrf()).param("name","Day10検証案件").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","NOT_STARTED")).andReturn().getResponse().getRedirectedUrl();
        String projectId=p.substring(p.lastIndexOf('/')+1);
        String path=mvc.perform(post("/tasks").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId).param("name","Day10検証").param("assigneeId",admin.getId().toString()).param("startDate","2026-12-10").param("dueDate","2026-12-20").param("status","NOT_STARTED")).andReturn().getResponse().getRedirectedUrl();
        long id=Long.parseLong(path.substring(path.lastIndexOf('/')+1));
        mvc.perform(get(path+"/edit").with(auth)).andExpect(status().isOk()).andExpect(content().string(containsString("Day10検証")));
        mvc.perform(get(path).with(auth)).andExpect(content().string(containsString("delete-dialog")));
        assertNotNull(tasks.findById(id)); // Opening or cancelling the dialog sends no delete request.
        mvc.perform(post(path+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId).param("name","更新済み").param("assigneeId",admin.getId().toString()).param("startDate","2026-12-11").param("dueDate","2026-12-21").param("status","COMPLETED")).andExpect(redirectedUrl(path));
        var completed=tasks.findById(id).getCompletedAt(); assertNotNull(completed); assertEquals("更新済み",tasks.findById(id).getName());
        mvc.perform(get(p).with(auth)).andExpect(content().string(containsString("進捗率 100%"))).andExpect(content().string(containsString("完了 1件")));
        mvc.perform(post(path+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId).param("name","再更新").param("assigneeId",admin.getId().toString()).param("startDate","2026-12-11").param("dueDate","2026-12-21").param("status","COMPLETED")).andExpect(redirectedUrl(path));
        assertEquals(completed,tasks.findById(id).getCompletedAt());
        mvc.perform(post(p+"/edit").with(auth).with(csrf()).param("name","Day10検証案件").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","COMPLETED")).andExpect(redirectedUrl(p));
        mvc.perform(post(path+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId).param("name","禁止操作").param("assigneeId",admin.getId().toString()).param("startDate","2026-12-11").param("dueDate","2026-12-21").param("status","COMPLETED")).andExpect(model().hasErrors());
        mvc.perform(post(path+"/delete").with(auth).with(csrf())).andExpect(redirectedUrl(path)).andExpect(flash().attributeExists("error"));
        assertEquals("再更新",tasks.findById(id).getName());
        mvc.perform(post(p+"/edit").with(auth).with(csrf()).param("name","Day10検証案件").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","IN_PROGRESS")).andExpect(redirectedUrl(p));
        mvc.perform(post(path+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId).param("name","進行中").param("assigneeId",admin.getId().toString()).param("startDate","2026-12-11").param("dueDate","2026-12-21").param("status","IN_PROGRESS")).andExpect(redirectedUrl(path));
        assertNull(tasks.findById(id).getCompletedAt());
        mvc.perform(post(path+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId).param("name","期間外").param("assigneeId",admin.getId().toString()).param("startDate","2026-11-30").param("dueDate","2026-12-21").param("status","IN_PROGRESS")).andExpect(model().hasErrors());
        assertEquals("進行中",tasks.findById(id).getName());
        mvc.perform(post(path+"/delete").with(auth).with(csrf())).andExpect(redirectedUrl("/tasks"));
        assertNull(tasks.findById(id));
        mvc.perform(get(p).with(auth)).andExpect(content().string(containsString("進捗率 0%"))).andExpect(content().string(containsString("関連タスクはありません。")));
        mvc.perform(post(path+"/delete").with(auth).with(csrf())).andExpect(status().isNotFound());
    }
    @Test void registrationAndProjectRulesAreRolledBack() throws Exception {
        var admin=users.findByUsername("admin");var auth=user(new KumitateUser(admin));var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var p=mvc.perform(post("/projects").with(auth).with(csrf()).param("name","Day9検証案件").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","NOT_STARTED")).andReturn().getResponse().getRedirectedUrl();
        String id=p.substring(p.lastIndexOf('/')+1);
        var result=mvc.perform(post("/tasks").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",id).param("name","Day9 <検証>").param("assigneeId",admin.getId().toString()).param("startDate","2026-12-10").param("dueDate","2026-12-20").param("status","COMPLETED")).andExpect(status().is3xxRedirection()).andReturn();
        String path=result.getResponse().getRedirectedUrl();Long taskId=Long.valueOf(path.substring(path.lastIndexOf('/')+1));
        var completedAt=tasks.findById(taskId).getCompletedAt(); assertNotNull(completedAt);
        assertNotNull(jdbc.queryForObject("SELECT completed_at FROM tasks WHERE id=?", java.sql.Timestamp.class, taskId));
        mvc.perform(get(path).with(auth)).andExpect(status().isOk()).andExpect(content().string(containsString("Day9 &lt;検証&gt;")))
            .andExpect(content().string(containsString("<dt>完了日時</dt><dd>"+completedAt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"))+"</dd>")));
        mvc.perform(get("/tasks").with(auth)).andExpect(status().isOk())
            .andExpect(content().string(containsString("aria-label=\"2026/12/10\"")))
            .andExpect(content().string(containsString("<span>2026/</span><br class=\"task-date-break\"><span>12/10</span>")));
        mvc.perform(get(p).with(auth)).andExpect(content().string(containsString("進捗率 100%"))).andExpect(content().string(containsString("Day9 &lt;検証&gt;")));
        mvc.perform(post("/tasks").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",id).param("name","期間外").param("assigneeId",admin.getId().toString()).param("startDate","2026-11-30").param("dueDate","2026-12-20").param("status","NOT_STARTED")).andExpect(model().hasErrors());
        mvc.perform(post(p+"/delete").with(auth).with(csrf())).andExpect(flash().attributeExists("error"));
        mvc.perform(post(p+"/edit").with(auth).with(csrf()).param("name","Day9検証案件").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","COMPLETED")).andExpect(redirectedUrl(p));
        mvc.perform(post("/tasks").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",id).param("name","完了案件").param("assigneeId",admin.getId().toString()).param("startDate","2026-12-10").param("dueDate","2026-12-20").param("status","NOT_STARTED")).andExpect(model().hasErrors());
        assertEquals(1,tasks.findByProjectId(Long.valueOf(id)).size());
    }
    @Test void incompleteTaskPreventsProjectCompletionAndPeriodChange() throws Exception {
        var admin=users.findByUsername("admin");var auth=user(new KumitateUser(admin));var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String p=mvc.perform(post("/projects").with(auth).with(csrf()).param("name","Day9整合性検証").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","NOT_STARTED")).andReturn().getResponse().getRedirectedUrl();
        String id=p.substring(p.lastIndexOf('/')+1);
        String taskPath=mvc.perform(post("/tasks").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",id).param("name","未完了検証").param("assigneeId",admin.getId().toString()).param("startDate","2026-12-10").param("dueDate","2026-12-20").param("status","NOT_STARTED")).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        Long taskId=Long.valueOf(taskPath.substring(taskPath.lastIndexOf('/')+1));
        assertNull(tasks.findById(taskId).getCompletedAt());
        assertNull(jdbc.queryForObject("SELECT completed_at FROM tasks WHERE id=?", java.sql.Timestamp.class, taskId));
        mvc.perform(get(taskPath).with(auth)).andExpect(content().string(containsString("<dt>完了日時</dt><dd>—</dd>")));
        mvc.perform(get(p).with(auth)).andExpect(content().string(containsString("未着手 1件"))).andExpect(content().string(containsString("進捗率 0%")));
        mvc.perform(post(p+"/edit").with(auth).with(csrf()).param("name","Day9整合性検証").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","COMPLETED")).andExpect(model().hasErrors());
        mvc.perform(post(p+"/edit").with(auth).with(csrf()).param("name","Day9整合性検証").param("managerId",admin.getId().toString()).param("startDate","2026-12-11").param("dueDate","2026-12-31").param("status","IN_PROGRESS")).andExpect(model().hasErrors());
        String doingPath=mvc.perform(post("/tasks").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",id).param("name","進行中検証").param("assigneeId",admin.getId().toString()).param("startDate","2026-12-10").param("dueDate","2026-12-20").param("status","IN_PROGRESS")).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        Long doingId=Long.valueOf(doingPath.substring(doingPath.lastIndexOf('/')+1));
        assertNull(jdbc.queryForObject("SELECT completed_at FROM tasks WHERE id=?", java.sql.Timestamp.class, doingId));
        mvc.perform(get(doingPath).with(auth)).andExpect(content().string(containsString("<dt>完了日時</dt><dd>—</dd>")));
    }
}
