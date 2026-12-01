package com.kumitate;

import com.kumitate.mapper.ProjectMapper;
import com.kumitate.mapper.UserMapper;
import com.kumitate.mapper.TaskMapper;
import com.kumitate.security.KumitateUser;
import com.kumitate.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest @Transactional @EnabledIfEnvironmentVariable(named="KUMITATE_DB_TEST",matches="true")
class ProjectDatabaseTest {
    @Autowired WebApplicationContext context; @Autowired UserMapper users; @Autowired ProjectMapper projects; @Autowired TaskMapper tasks;
    @Autowired JdbcTemplate jdbc;
    @Autowired org.mybatis.spring.SqlSessionTemplate sqlSession;
    @Test void createAndDisplayAreRolledBack() throws Exception {
        var admin=users.findByUsername("admin"); assertNotNull(admin);
        var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var result=mvc.perform(post("/projects").with(user(new KumitateUser(admin))).with(csrf()).param("name","検証案件 <test>").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","NOT_STARTED"))
                .andExpect(status().is3xxRedirection()).andReturn();
        String path=result.getResponse().getRedirectedUrl(); assertNotNull(path); Long id=Long.valueOf(path.substring(path.lastIndexOf('/')+1));
        assertEquals("検証案件 <test>",projects.findById(id).getName());
        mvc.perform(get(path).with(user(new KumitateUser(admin)))).andExpect(status().isOk()).andExpect(content().string(containsString("検証案件 &lt;test&gt;")));
        mvc.perform(get("/projects").with(user(new KumitateUser(admin)))).andExpect(status().isOk()).andExpect(content().string(containsString("検証案件 &lt;test&gt;")))
            .andExpect(content().string(containsString("aria-label=\"2026/12/01\"")))
            .andExpect(content().string(containsString("<span>2026/</span><br class=\"project-date-break\"><span>12/01</span>")));
        assertEquals(0,ProjectService.progress(tasks.findByProjectId(id)));
        var existingTasks=tasks.findByProjectId(1L);
        long progress=ProjectService.progress(existingTasks);
        mvc.perform(get("/projects/1").with(user(new KumitateUser(admin)))).andExpect(status().isOk()).andExpect(content().string(containsString("進捗率 " + progress + "%")));
    }
    @Test void updateDeleteAndTaskRulesAreRolledBack() throws Exception {
        var admin=users.findByUsername("admin"); assertNotNull(admin);
        var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var auth=user(new KumitateUser(admin));
        var result=mvc.perform(post("/projects").with(auth).with(csrf()).param("name","編集前").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","NOT_STARTED")).andExpect(status().is3xxRedirection()).andReturn();
        String path=result.getResponse().getRedirectedUrl(); Long id=Long.valueOf(path.substring(path.lastIndexOf('/')+1));
        mvc.perform(get(path+"/edit").with(auth)).andExpect(status().isOk()).andExpect(content().string(containsString("編集前")));
        mvc.perform(post(path+"/edit").with(auth).with(csrf()).param("name","編集後").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","IN_PROGRESS")).andExpect(redirectedUrl(path));
        assertEquals("編集後",projects.findById(id).getName());
        mvc.perform(get(path).with(auth)).andExpect(content().string(containsString("編集後"))).andExpect(content().string(containsString("delete-dialog")));
        mvc.perform(get("/projects").with(auth)).andExpect(content().string(containsString("編集後")));
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status) VALUES (?,?,?,?,?,?)",id,"関連タスク",admin.getId(),"2026-12-10","2026-12-20","NOT_STARTED");
        sqlSession.clearCache();
        mvc.perform(post(path+"/edit").with(auth).with(csrf()).param("name","関連タスク保持").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","IN_PROGRESS")).andExpect(redirectedUrl(path));
        assertEquals(1,tasks.findByProjectId(id).size());
        mvc.perform(post(path+"/edit").with(auth).with(csrf()).param("name","完了不可").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","COMPLETED")).andExpect(model().hasErrors());
        mvc.perform(post(path+"/edit").with(auth).with(csrf()).param("name","不正変更").param("managerId",admin.getId().toString()).param("startDate","2026-12-11").param("dueDate","2026-12-31").param("status","COMPLETED")).andExpect(model().hasErrors());
        mvc.perform(post(path+"/delete").with(auth).with(csrf())).andExpect(redirectedUrl(path)).andExpect(flash().attributeExists("error"));
        assertEquals("関連タスク保持",projects.findById(id).getName()); assertEquals(1,tasks.findByProjectId(id).size());
        jdbc.update("DELETE FROM tasks WHERE project_id=?",id);
        sqlSession.clearCache();
        mvc.perform(post(path+"/delete").with(auth).with(csrf())).andExpect(redirectedUrl("/projects")).andExpect(flash().attributeExists("success"));
        assertNull(projects.findById(id));
        mvc.perform(post(path+"/delete").with(auth).with(csrf())).andExpect(status().isNotFound());
    }
}
