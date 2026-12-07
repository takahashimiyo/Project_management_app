package com.kumitate;

import com.kumitate.dto.DashboardData;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

/** Writes are rolled back; this workflow is enabled only for the isolated validation DB. */
@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_ISOLATED_CACHE_TEST", matches="true")
class Phase4WorkflowDatabaseTest {
    @Autowired WebApplicationContext context;
    @Autowired UserMapper users;
    @Autowired JdbcTemplate jdbc;

    private User fixture(String name, String role) {
        var u = new User();
        u.setUsername("p4_" + UUID.randomUUID().toString().replace("-", ""));
        u.setName(name); u.setRole(role); u.setPasswordHash("test-fixture-hash");
        users.insert(u); return u;
    }
    private DashboardData dashboard(MockMvc mvc, RequestPostProcessor auth) throws Exception {
        return (DashboardData) mvc.perform(get("/dashboard").with(auth)).andExpect(status().isOk())
            .andReturn().getModelAndView().getModel().get("dashboard");
    }
    @Test void projectTaskProgressAndDashboardRemainConsistentAcrossWorkflow() throws Exception {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        var admin=fixture("Phase4管理者", "ADMIN"); var a=fixture("Phase4担当甲", "USER"); var b=fixture("Phase4担当乙", "USER");
        var auth=user(new KumitateUser(admin)); var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var before=dashboard(mvc,auth);
        var today=LocalDate.now(ZoneId.of("Asia/Tokyo")); var start=today.minusDays(2).toString(); var end=today.plusDays(20).toString();
        String project=mvc.perform(post("/projects").with(auth).with(csrf()).param("name","【Phase4検証】案件")
            .param("managerId",admin.getId().toString()).param("startDate",start).param("dueDate",end).param("status","NOT_STARTED"))
            .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertNotNull(project); String projectId=project.substring(project.lastIndexOf('/')+1);
        mvc.perform(get(project).with(auth)).andExpect(content().string(containsString("進捗率 0%")));
        assertEquals(before.projects().total()+1,dashboard(mvc,auth).projects().total());
        assertEquals(before.projects().inProgress(),dashboard(mvc,auth).projects().inProgress());
        String[] taskPaths=new String[4]; String[] states={"COMPLETED","IN_PROGRESS","NOT_STARTED","NOT_STARTED"};
        for(int i=0;i<4;i++) {
            taskPaths[i]=mvc.perform(post("/tasks").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId)
                .param("name","【Phase4検証】タスク"+i).param("assigneeId",(i<2?a:b).getId().toString())
                .param("startDate",start).param("dueDate",today.plusDays(i).toString()).param("status",states[i]))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
            assertNotNull(taskPaths[i]);
        }
        var after=dashboard(mvc,auth);
        assertEquals(before.tasks().total()+4,after.tasks().total());
        assertEquals(before.tasks().completed()+1,after.tasks().completed());
        assertEquals(before.tasks().notStarted()+before.tasks().inProgress()+3,after.tasks().notStarted()+after.tasks().inProgress());
        mvc.perform(get(project).with(auth)).andExpect(status().isOk()).andExpect(content().string(containsString("進捗率 25%")));
        mvc.perform(get(project).param("tab","gantt").with(auth)).andExpect(status().isOk()).andExpect(content().string(containsString("【Phase4検証】タスク3")));
        long first=Long.parseLong(taskPaths[0].substring(taskPaths[0].lastIndexOf('/')+1));
        assertNotNull(jdbc.queryForObject("SELECT completed_at FROM tasks WHERE id=?", java.sql.Timestamp.class, first));
        mvc.perform(post(project+"/edit").with(auth).with(csrf()).param("name","【Phase4検証】案件")
            .param("managerId",admin.getId().toString()).param("startDate",start).param("dueDate",end).param("status","COMPLETED"))
            .andExpect(model().hasErrors());
        mvc.perform(post(project+"/edit").with(auth).with(csrf()).param("name","【Phase4検証】案件")
            .param("managerId",admin.getId().toString()).param("startDate",start).param("dueDate",end).param("status","IN_PROGRESS"))
            .andExpect(redirectedUrl(project));
        assertEquals(before.projects().inProgress()+1,dashboard(mvc,auth).projects().inProgress());
        mvc.perform(get(project).with(auth)).andExpect(content().string(containsString("進捗率 25%")));
        mvc.perform(get("/projects").with(auth).param("status","IN_PROGRESS"))
            .andExpect(content().string(containsString("【Phase4検証】案件")));
        mvc.perform(post(taskPaths[1]+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId)
            .param("name","【Phase4検証】タスク1").param("assigneeId",b.getId().toString()).param("startDate",start)
            .param("dueDate",today.plusDays(1).toString()).param("status","COMPLETED")).andExpect(redirectedUrl(taskPaths[1]));
        mvc.perform(get(project).with(auth)).andExpect(content().string(containsString("進捗率 50%")));
        assertEquals(before.tasks().completed()+2,dashboard(mvc,auth).tasks().completed());
        mvc.perform(get(project).param("tab","gantt").with(auth)).andExpect(content().string(containsString("Phase4担当乙")));
        mvc.perform(get("/tasks").with(auth).param("assignee",b.getId().toString())).andExpect(status().isOk())
            .andExpect(content().string(containsString("【Phase4検証】タスク1")));
        mvc.perform(get("/tasks").with(user(new KumitateUser(b))).param("assignee","me").param("due","upcoming"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("【Phase4検証】タスク3")))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("【Phase4検証】タスク0"))));
        String oldAssigneeList=mvc.perform(get("/tasks").with(auth).param("assignee",a.getId().toString()))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertFalse(oldAssigneeList.contains("【Phase4検証】タスク1"));
        mvc.perform(post(taskPaths[0]+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId)
            .param("name","【Phase4検証】タスク0").param("assigneeId",a.getId().toString()).param("startDate",start)
            .param("dueDate",today.toString()).param("status","IN_PROGRESS")).andExpect(redirectedUrl(taskPaths[0]));
        assertNull(jdbc.queryForObject("SELECT completed_at FROM tasks WHERE id=?", java.sql.Timestamp.class, first));
        mvc.perform(get(project).with(auth)).andExpect(content().string(containsString("進捗率 25%")));
        for (int i : new int[]{0,2,3}) {
            mvc.perform(post(taskPaths[i]+"/update").with(auth).with(csrf()).param("priority","MEDIUM").param("projectId",projectId)
                .param("name","【Phase4検証】タスク"+i).param("assigneeId",(i==0?a:b).getId().toString())
                .param("startDate",start).param("dueDate",today.plusDays(i).toString()).param("status","COMPLETED"))
                .andExpect(redirectedUrl(taskPaths[i]));
        }
        mvc.perform(get(project).with(auth)).andExpect(content().string(containsString("進捗率 100%")));
        assertEquals("IN_PROGRESS", jdbc.queryForObject("SELECT status FROM projects WHERE id=?", String.class, Long.valueOf(projectId)));
        assertEquals(before.tasks().completed()+4,dashboard(mvc,auth).tasks().completed());
        mvc.perform(post(project+"/edit").with(auth).with(csrf()).param("name","【Phase4検証】案件")
            .param("managerId",admin.getId().toString()).param("startDate",start).param("dueDate",end).param("status","COMPLETED"))
            .andExpect(redirectedUrl(project));
        assertEquals(before.projects().inProgress(),dashboard(mvc,auth).projects().inProgress());
        assertEquals(before.projects().completed()+1,dashboard(mvc,auth).projects().completed());
        mvc.perform(get("/projects").with(auth).param("status","COMPLETED"))
            .andExpect(content().string(containsString("【Phase4検証】案件")));
        mvc.perform(post(taskPaths[0]+"/delete").with(auth).with(csrf())).andExpect(redirectedUrl(taskPaths[0]))
            .andExpect(flash().attributeExists("error"));
        mvc.perform(post(project+"/delete").with(auth).with(csrf())).andExpect(redirectedUrl(project))
            .andExpect(flash().attributeExists("error"));
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM tasks WHERE project_id=?", Integer.class, Long.valueOf(projectId)));
    }
}
