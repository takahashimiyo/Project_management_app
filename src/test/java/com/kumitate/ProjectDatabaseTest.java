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
    @Test void createAndDisplayAreRolledBack() throws Exception {
        var admin=users.findByUsername("admin"); assertNotNull(admin);
        var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var result=mvc.perform(post("/projects").with(user(new KumitateUser(admin))).with(csrf()).param("name","検証案件 <test>").param("managerId",admin.getId().toString()).param("startDate","2026-12-01").param("dueDate","2026-12-31").param("status","NOT_STARTED"))
                .andExpect(status().is3xxRedirection()).andReturn();
        String path=result.getResponse().getRedirectedUrl(); assertNotNull(path); Long id=Long.valueOf(path.substring(path.lastIndexOf('/')+1));
        assertEquals("検証案件 <test>",projects.findById(id).getName());
        mvc.perform(get(path).with(user(new KumitateUser(admin)))).andExpect(status().isOk()).andExpect(content().string(containsString("検証案件 &lt;test&gt;")));
        mvc.perform(get("/projects").with(user(new KumitateUser(admin)))).andExpect(status().isOk()).andExpect(content().string(containsString("検証案件 &lt;test&gt;")));
        assertEquals(0,ProjectService.progress(tasks.findByProjectId(id)));
        var existingTasks=tasks.findByProjectId(1L);
        long progress=ProjectService.progress(existingTasks);
        mvc.perform(get("/projects/1").with(user(new KumitateUser(admin)))).andExpect(status().isOk()).andExpect(content().string(containsString("進捗率 " + progress + "%")));
    }
}
