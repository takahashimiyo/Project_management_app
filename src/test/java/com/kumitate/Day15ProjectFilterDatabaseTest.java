package com.kumitate;

import com.kumitate.dto.ListFilter;
import com.kumitate.mapper.ProjectMapper;
import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import com.kumitate.service.ProjectService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_CONSTRAINT_TEST", matches="true")
class Day15ProjectFilterDatabaseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired ProjectMapper mapper;
    @Autowired ProjectService service;
    @Autowired WebApplicationContext context;
    @Autowired org.mybatis.spring.SqlSessionTemplate session;
    long first, second;

    @BeforeEach void fixtures() {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES ('day15persona','同名検証','hash-a','USER'),('day15personb','同名検証','hash-b','ADMIN')");
        first=jdbc.queryForObject("SELECT id FROM users WHERE username='day15persona'", Long.class);
        second=jdbc.queryForObject("SELECT id FROM users WHERE username='day15personb'", Long.class);
        add("a", "D15Cafe", first, "IN_PROGRESS", "2100-01-03");
        add("b", "d15café", second, "NOT_STARTED", "2100-01-02");
        add("c", "Ｄ１５ＣＡＦＥ", first, "COMPLETED", "2100-01-01");
        add("kana-a", "D15か", first, "IN_PROGRESS", "2100-01-04");
        add("kana-b", "D15ｶ", first, "IN_PROGRESS", "2100-01-05");
        add("space-a", "D15End", first, "IN_PROGRESS", "2100-01-06");
        add("space-b", "D15End ", first, "IN_PROGRESS", "2100-01-07");
        add("special", "D15日本 &+%😀", second, "IN_PROGRESS", "2100-01-08");
        add("supplementary", "😀".repeat(100), second, "IN_PROGRESS", "2100-01-08");
        add("null", null, first, "IN_PROGRESS", "2100-01-09");
        add("empty", "", first, "IN_PROGRESS", "2100-01-10");
        add("blank", " 　", first, "IN_PROGRESS", "2100-01-11");
        session.clearCache();
    }
    void add(String name, String client, long manager, String status, String due) {
        jdbc.update("INSERT INTO projects(name,client_name,manager_id,start_date,due_date,status) VALUES (?,?,?,'2099-01-01',?,?)", "D15-"+name,client,manager,due,status);
    }
    List<String> names(String completion, String status, String client, Long manager) {
        return mapper.findWithConditions(completion,status,client,manager).stream().map(p -> p.getName()).filter(n -> n.startsWith("D15-")).toList();
    }
    @Test void collationCandidatesAndWhitespaceRemainConsistent() {
        var candidates=service.clientOptions("d15café");
        assertEquals(1,candidates.stream().filter(c -> c.value().equals(mapper.findClientRepresentative("D15Cafe"))).count());
        assertEquals(1,candidates.stream().filter(c -> c.selected()).count());
        assertEquals(List.of("D15-c","D15-b","D15-a"), names(null,null,"D15CAFE",null));
        assertEquals(List.of("D15-kana-a","D15-kana-b"), names(null,null,"D15カ",null));
        assertEquals(List.of("D15-space-a"),names(null,null,"D15End",null));
        assertEquals(List.of("D15-space-b"),names(null,null,"D15End ",null));
        assertTrue(candidates.stream().anyMatch(c -> c.value().equals("D15End ") && c.label().contains("末尾空白：半")));
        assertTrue(candidates.stream().noneMatch(c -> c.value().isBlank() || c.value().equals(" 　")));
        assertEquals("D15日本 &+%😀",service.clientOptions("D15日本 &+%😀").stream().filter(c -> c.selected()).findFirst().orElseThrow().value());
        assertEquals(100,jdbc.queryForObject("SELECT CHAR_LENGTH(client_name) FROM projects WHERE name='D15-supplementary'",Integer.class));
        assertEquals(List.of("D15-supplementary"),names(null,null,"😀".repeat(100),second));
        assertTrue(service.clientOptions("不存在&<>").stream().anyMatch(c -> c.selected() && c.value().equals("不存在&<>")));
    }
    @Test void andFiltersAndAuthenticatedMeUseIdsAndPreserveOrder() {
        assertEquals(List.of("D15-a"),names(null,"IN_PROGRESS","d15café",first));
        assertEquals(List.of("D15-b","D15-a"),names("incomplete",null,"D15Cafe",null));
        assertEquals(List.of("D15-a"),names("incomplete",null,"D15Cafe",first));
        assertEquals(List.of("D15-b"),names(null,null,"D15Cafe",second));
        assertEquals(List.of("D15-a"),service.filtered(new ListFilter("incomplete",null,null,null,"d15café","me"),first).stream().map(p->p.getName()).filter(n->n.startsWith("D15-")).toList());
        assertThrows(IllegalArgumentException.class,()->service.filtered(new ListFilter(null,null,null,null,null,"9223372036854775807"),first));
    }
    @Test void sameNamesAndUntrustedValuesAreSafelyRenderedForBothRoles() throws Exception {
        User actor=service.manager(first); var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var page=mvc.perform(get("/projects").with(user(new KumitateUser(actor))).param("client","不存在&<>"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("条件に該当するプロジェクトはありません。")))
            .andExpect(content().string(containsString("不存在&amp;&lt;&gt;")))
            .andExpect(content().string(containsString("同名検証（1）"))).andExpect(content().string(containsString("同名検証（2）")))
            .andExpect(content().string(not(containsString("day15personb")))).andExpect(content().string(not(containsString("hash-b"))))
            .andReturn().getResponse().getContentAsString();
        assertFalse(page.contains("不存在&<>"));
        mvc.perform(get("/projects").with(user(new KumitateUser(actor))).param("client","D15日本 &+%😀").param("manager",Long.toString(second)))
            .andExpect(status().isOk()).andExpect(content().string(containsString("D15-special")));
        mvc.perform(get(java.net.URI.create("/projects?client=D15%E6%97%A5%E6%9C%AC%20%26%2B%25%F0%9F%98%80"))
                .with(user(new KumitateUser(service.manager(second)))))
            .andExpect(status().isOk()).andExpect(content().string(containsString("D15-special")))
            .andExpect(content().string(containsString("D15End")));
    }
}
