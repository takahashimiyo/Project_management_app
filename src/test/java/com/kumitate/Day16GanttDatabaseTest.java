package com.kumitate;

import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import com.kumitate.service.ProjectService;
import java.util.UUID;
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
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_CONSTRAINT_TEST",matches="true")
class Day16GanttDatabaseTest {
    @Autowired JdbcTemplate jdbc; @Autowired UserMapper users; @Autowired ProjectService service;
    @Autowired WebApplicationContext context; @Autowired org.mybatis.spring.SqlSessionTemplate session;
    long first, second, outside, project; MockMvc mvc; KumitateUser actor;
    @BeforeEach void setup() {
        assertEquals("kumitate_test",jdbc.queryForObject("SELECT DATABASE()",String.class));
        String suffix=UUID.randomUUID().toString().replace("-","");
        first=addUser("a"+suffix,"Day16同名"); second=addUser("b"+suffix,"Day16同名"); outside=addUser("c"+suffix,"Day16担当外");
        jdbc.update("UPDATE users SET role='ADMIN' WHERE id=?",second);
        jdbc.update("INSERT INTO projects(name,manager_id,start_date,due_date,status) VALUES ('Day16案件',?,'2026-12-30','2027-01-05','IN_PROGRESS')",first);
        project=jdbc.queryForObject("SELECT LAST_INSERT_ID()",Long.class);
        addTask("Day16先",first,"2026-12-30","2026-12-31","NOT_STARTED");
        addTask("Day16後",second,"2027-01-02","2027-01-03","COMPLETED");
        addTask("Day16中",first,"2027-01-01","2027-01-01","IN_PROGRESS");
        session.clearCache(); actor=new KumitateUser(users.findById(first));
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    long addUser(String username,String name) {
        jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES (?,?,?,'USER')",username,name,"test-hash");
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()",Long.class);
    }
    void addTask(String name,long assignee,String start,String due,String status) {
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status,completed_at) VALUES (?,?,?,?,?,?,CASE WHEN ?='COMPLETED' THEN CURRENT_TIMESTAMP ELSE NULL END)",project,name,assignee,start,due,status,status);
    }
    @Test void bothRoutesKeepFullAxisTotalsRowsCandidatesAndTabLinks() throws Exception {
        var names=ProjectService.managerOptions(service.managers());
        String firstLabel=names.stream().filter(n->n.id().equals(first)).findFirst().orElseThrow().label();
        String secondLabel=names.stream().filter(n->n.id().equals(second)).findFirst().orElseThrow().label();
        for(String path:new String[]{"/projects/"+project+"?tab=gantt", "/projects/"+project+"/schedule"}) {
            mvc.perform(get(path).with(user(actor)).param("assigneeId",Long.toString(first)))
                .andExpect(status().isOk()).andExpect(content().string(containsString(firstLabel)))
                .andExpect(content().string(containsString(secondLabel))).andExpect(content().string(not(containsString("Day16担当外"))))
                .andExpect(content().string(containsString("表示タスク 2件 / 全3件"))).andExpect(content().string(containsString("進捗率 33%")))
                .andExpect(content().string(containsString("未着手 1件 / 進行中 1件 / 完了 1件")))
                .andExpect(content().string(containsString("Day16先"))).andExpect(content().string(containsString("Day16中")))
                .andExpect(content().string(not(containsString("Day16後")))).andExpect(content().string(containsString("2026-12-30")))
                .andExpect(content().string(containsString("2027-01-05"))).andExpect(content().string(containsString("left:calc(2 * 42px);width:calc(1 * 42px)")))
                .andExpect(content().string(containsString("assigneeId="+first)));
        }
        mvc.perform(get("/projects/"+project).with(user(actor)).param("assigneeId",Long.toString(first)))
            .andExpect(status().isOk()).andExpect(content().string(containsString("tab=gantt&amp;assigneeId="+first)))
            .andExpect(content().string(containsString("Day16後")));
        mvc.perform(get("/projects/"+project+"/schedule").with(user(actor)))
            .andExpect(content().string(containsString("表示タスク 3件 / 全3件"))).andExpect(content().string(containsString("Day16後")));
        mvc.perform(get("/projects/"+project+"/schedule")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/projects/"+project+"/schedule").with(user(new KumitateUser(users.findById(second)))).param("assigneeId",Long.toString(second)))
            .andExpect(status().isOk()).andExpect(content().string(containsString("表示タスク 1件 / 全3件")));
    }
    @Test void invalidOutsideAndChangedAssigneeRemainSafe() throws Exception {
        String path="/projects/"+project+"/schedule";
        for(String bad:new String[]{"","0","-1","abc","9223372036854775808","9223372036854775807"})
            mvc.perform(get(path).with(user(actor)).param("assigneeId",bad)).andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("Day16先")))).andExpect(content().string(containsString("クリア")));
        mvc.perform(get(path).with(user(actor)).param("assigneeId","1","1")).andExpect(status().isBadRequest());
        mvc.perform(get("/projects/"+project).with(user(actor)).param("tab","gantt").param("assigneeId", ""))
            .andExpect(status().isBadRequest()).andExpect(content().string(containsString("クリア")));
        mvc.perform(get(path).with(user(actor)).param("assigneeId",Long.toString(outside)))
            .andExpect(status().isOk()).andExpect(content().string(containsString("現在の条件：担当外")))
            .andExpect(content().string(containsString("表示タスク 0件 / 全3件"))).andExpect(content().string(containsString("条件に該当するタスクはありません。")))
            .andExpect(content().string(containsString("value=\""+outside+"\" disabled selected>現在の条件：担当外")));
        jdbc.update("UPDATE tasks SET assignee_id=? WHERE project_id=? AND assignee_id=?",second,project,first); session.clearCache();
        mvc.perform(get(path).with(user(actor)).param("assigneeId",Long.toString(first)))
            .andExpect(status().isOk()).andExpect(content().string(containsString("表示タスク 0件 / 全3件")));
        jdbc.update("DELETE FROM tasks WHERE project_id=?",project); session.clearCache();
        mvc.perform(get(path).with(user(actor)).param("assigneeId",Long.toString(first)))
            .andExpect(status().isOk()).andExpect(content().string(containsString("関連タスクはありません。")))
            .andExpect(content().string(containsString("表示タスク 0件 / 全0件"))).andExpect(content().string(containsString("2027-01-05")));
    }
}
