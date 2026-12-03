package com.kumitate;

import com.kumitate.mapper.DashboardMapper;
import com.kumitate.mapper.ProjectMapper;
import com.kumitate.mapper.TaskMapper;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest @Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_CONSTRAINT_TEST", matches="true")
class ListFilterDatabaseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired ProjectMapper projects;
    @Autowired TaskMapper tasks;
    @Autowired DashboardMapper dashboard;
    @Autowired com.kumitate.service.TaskService taskService;
    long user, other, project;
    final LocalDate date=LocalDate.of(2099,12,31);
    @BeforeEach void setup() {
        assertEquals("kumitate_day2_validation",jdbc.queryForObject("SELECT DATABASE()",String.class));
        jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES ('p2-a','同姓同名','x','USER'),('p2-b','同姓同名','x','USER')");
        user=jdbc.queryForObject("SELECT id FROM users WHERE username='p2-a'",Long.class);
        other=jdbc.queryForObject("SELECT id FROM users WHERE username='p2-b'",Long.class);
        jdbc.update("INSERT INTO projects(name,manager_id,start_date,due_date,status) VALUES ('p2-test',?,'2099-01-01','2100-12-31','IN_PROGRESS')",user);
        project=jdbc.queryForObject("SELECT id FROM projects WHERE name='p2-test'",Long.class);
    }
    void add(String name, LocalDate due, String status, long assignee) {
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status,completed_at) VALUES (?,?,?,'2099-01-01',?,?,CASE WHEN ?='COMPLETED' THEN CURRENT_TIMESTAMP ELSE NULL END)",project,name,assignee,due,status,status);
    }
    List<String> names(String completion,String status,Long assignee,String due) {
        return tasks.findFiltered(completion,status,assignee,due,date,date.plusDays(7)).stream().filter(t->t.getProjectId().equals(project)).map(t->t.getName()).toList();
    }
    @Test void dueBoundariesAndDashboardCounts() {
        add("past",date.minusDays(1),"NOT_STARTED",user); add("today",date,"IN_PROGRESS",user);
        add("tomorrow",date.plusDays(1),"NOT_STARTED",user); add("seven",date.plusDays(7),"IN_PROGRESS",user);
        add("eight",date.plusDays(8),"NOT_STARTED",user); add("done",date,"COMPLETED",user);
        assertEquals(List.of("past"),names(null,null,user,"overdue"));
        assertEquals(List.of("today"),names(null,null,user,"today"));
        assertEquals(List.of("tomorrow","seven"),names(null,null,user,"upcoming"));
        assertEquals(List.of("past","today","tomorrow","seven"),names(null,null,user,"through7"));
        assertEquals(List.of("past","tomorrow"),names(null,"NOT_STARTED",user,"through7"));
        assertEquals(6,names(null,null,user,null).size());
        var counts=dashboard.countDue(date,date.plusDays(7),user);
        assertEquals(counts.all(),names("incomplete",null,user,"through7").size());
        assertEquals(counts.today(),names("incomplete",null,user,"today").size());
        assertEquals(counts.overdue(),names("incomplete",null,user,"overdue").size());
        assertEquals(counts.upcoming(),names("incomplete",null,user,"upcoming").size());
        assertEquals(dashboard.countMine(user),names("incomplete",null,user,null).size());
    }
    @Test void statusAssigneeOrderingAndNoLimit() {
        for (int i=0;i<7;i++) add("item"+i,date,"NOT_STARTED",user);
        add("other",date,"IN_PROGRESS",other); add("finished",date,"COMPLETED",user);
        assertEquals(7,names(null,"NOT_STARTED",user,null).size());
        assertEquals(List.of("other"),names(null,"IN_PROGRESS",other,null));
        assertEquals(List.of("finished"),names(null,"COMPLETED",user,null));
        assertEquals(7,names("incomplete",null,user,null).size());
        assertEquals(7,dashboard.countDue(date,date.plusDays(7),user).all());
        assertEquals(5,dashboard.dueTasks(date,date.plusDays(7),user,"all").size());
        assertEquals(List.of("item0","item1","item2","item3","item4","item5","item6"),names(null,"NOT_STARTED",user,null));
        assertTrue(names(null,"IN_PROGRESS",user,null).isEmpty());
    }
    @Test void projectsIncludeEmptyAndStatuses() {
        jdbc.update("INSERT INTO projects(name,manager_id,start_date,due_date,status) VALUES ('p2-pending',?,'2099-01-01','2100-01-01','NOT_STARTED'),('p2-done',?,'2099-01-01','2100-01-01','COMPLETED')",user,user);
        var incomplete=projects.findFiltered("incomplete",null);
        assertTrue(incomplete.stream().anyMatch(p->p.getId().equals(project)));
        assertTrue(incomplete.stream().anyMatch(p->p.getName().equals("p2-pending")));
        assertFalse(incomplete.stream().anyMatch(p->p.getName().equals("p2-done")));
        for (String status:List.of("NOT_STARTED","IN_PROGRESS","COMPLETED")) assertTrue(projects.findFiltered(null,status).stream().allMatch(p->p.getStatus().equals(status)));
        assertTrue(tasks.findByProjectId(project).isEmpty());
        assertEquals(0,com.kumitate.service.ProjectService.progress(tasks.findByProjectId(project)));
    }
    @Test void authenticatedMeAndExistingUserAreResolvedById() {
        add("mine",date,"NOT_STARTED",user); add("theirs",date,"NOT_STARTED",other);
        var me=new com.kumitate.dto.ListFilter(null,null,"me",null);
        assertEquals(List.of("mine"),taskService.filtered(me,user).stream().filter(t->t.getProjectId().equals(project)).map(t->t.getName()).toList());
        var selected=new com.kumitate.dto.ListFilter(null,null,Long.toString(other),null);
        assertEquals(List.of("theirs"),taskService.filtered(selected,user).stream().filter(t->t.getProjectId().equals(project)).map(t->t.getName()).toList());
        assertThrows(IllegalArgumentException.class,()->taskService.filtered(new com.kumitate.dto.ListFilter(null,null,"9223372036854775807",null),user));
    }
}
