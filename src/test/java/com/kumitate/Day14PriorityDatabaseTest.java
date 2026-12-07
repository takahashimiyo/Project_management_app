package com.kumitate;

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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_CONSTRAINT_TEST", matches="true")
class Day14PriorityDatabaseTest {
    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserMapper users;
    @Autowired org.mybatis.spring.SqlSessionTemplate sqlSession;

    @Test void priorityPersistsAcrossScreensAndNullEditing() throws Exception {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        User admin = new User(); admin.setUsername("d14_" + UUID.randomUUID().toString().replace("-", ""));
        admin.setName("優先度検証"); admin.setRole("ADMIN"); admin.setPasswordHash("test-fixture-hash"); users.insert(admin);
        var auth = user(new KumitateUser(admin));
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
        var start = today.minusDays(1).toString(); var end = today.plusDays(7).toString();
        String project = mvc.perform(post("/projects").with(auth).with(csrf()).param("name", "優先度検証案件")
            .param("managerId",admin.getId().toString()).param("startDate",start).param("dueDate",end).param("status","IN_PROGRESS"))
            .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        String projectId = project.substring(project.lastIndexOf('/') + 1);
        String[] paths = new String[3]; String[] priorities = {"HIGH", "MEDIUM", "LOW"}; String[] labels = {"高", "中", "低"};
        for (int i=0; i<3; i++) {
            paths[i] = mvc.perform(post("/tasks").with(auth).with(csrf()).param("projectId",projectId)
                .param("name","優先度検証"+i).param("assigneeId",admin.getId().toString())
                .param("startDate",start).param("dueDate",today.toString()).param("status","NOT_STARTED").param("priority",priorities[i]))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
            Long id=Long.valueOf(paths[i].substring(paths[i].lastIndexOf('/')+1));
            assertEquals(priorities[i], jdbc.queryForObject("SELECT priority FROM tasks WHERE id=?",String.class,id));
            mvc.perform(get(paths[i]).with(auth)).andExpect(content().string(containsString(">"+labels[i]+"</span>")));
        }
        var list=mvc.perform(get("/tasks").with(auth)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(list.indexOf("優先度検証0") < list.indexOf("優先度検証1"));
        assertTrue(list.indexOf("優先度検証1") < list.indexOf("優先度検証2"));
        var dashboard=mvc.perform(get("/dashboard").with(auth)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(dashboard.contains("優先度検証0")); assertTrue(dashboard.contains("優先度検証2"));
        Long id=Long.valueOf(paths[2].substring(paths[2].lastIndexOf('/')+1));
        jdbc.update("UPDATE tasks SET priority=NULL WHERE id=?", id);
        sqlSession.clearCache();
        mvc.perform(get(paths[2]).with(auth)).andExpect(content().string(containsString(">中</span>")));
        mvc.perform(get(paths[2]+"/edit").with(auth)).andExpect(content().string(containsString("value=\"MEDIUM\" selected=\"selected\"")));
        assertNull(jdbc.queryForObject("SELECT priority FROM tasks WHERE id=?",String.class,id));
        for (int i=0; i<priorities.length; i++) {
            String value = priorities[i];
            mvc.perform(post(paths[2]+"/update").with(auth).with(csrf()).param("projectId",projectId)
                .param("name","優先度検証2").param("assigneeId",admin.getId().toString()).param("startDate",start)
                .param("dueDate",today.toString()).param("status","NOT_STARTED").param("priority",value))
                .andExpect(redirectedUrl(paths[2]));
            assertEquals(value,jdbc.queryForObject("SELECT priority FROM tasks WHERE id=?",String.class,id));
            // No manual cache clearing: the normal Mapper update must invalidate its session cache.
            mvc.perform(get(paths[2]).with(auth)).andExpect(content().string(containsString(">"+labels[i]+"</span>")));
        }
        jdbc.update("UPDATE tasks SET priority=NULL WHERE id=?", id);
        sqlSession.clearCache();
        mvc.perform(post(paths[2]+"/update").with(auth).with(csrf()).param("projectId",projectId)
            .param("name","優先度検証2").param("assigneeId",admin.getId().toString()).param("startDate",start)
            .param("dueDate",today.toString()).param("status","NOT_STARTED").param("priority","MEDIUM"))
            .andExpect(redirectedUrl(paths[2]));
        assertEquals("MEDIUM",jdbc.queryForObject("SELECT priority FROM tasks WHERE id=?",String.class,id));
    }
}
