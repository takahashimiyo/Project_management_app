package com.kumitate;

import com.kumitate.mapper.DashboardMapper;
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

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_CONSTRAINT_TEST", matches="true")
class DashboardMapperDatabaseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired DashboardMapper mapper;
    @Autowired com.kumitate.mapper.ProjectMapper projects;
    @Autowired com.kumitate.mapper.TaskMapper tasks;
    @Autowired org.apache.ibatis.session.SqlSession sqlSession;
    long userId, projectId;
    final LocalDate date=LocalDate.of(2099,12,31);

    @BeforeEach void setup() {
        assertEquals("kumitate_day2_validation", jdbc.queryForObject("SELECT DATABASE()", String.class));
        jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES (?,?,?,?)", "dash-test", "同姓同名", "x", "USER");
        userId=jdbc.queryForObject("SELECT id FROM users WHERE username='dash-test'",Long.class);
        jdbc.update("INSERT INTO projects(name,manager_id,start_date,due_date,status) VALUES (?,?,?,?,?)", "dashboard test", userId, "2099-01-01", "2100-12-31", "IN_PROGRESS");
        projectId=jdbc.queryForObject("SELECT id FROM projects WHERE name='dashboard test'",Long.class);
    }
    long add(String name, LocalDate due, String priority, String status) {
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status,priority,completed_at) VALUES (?,?,?,?,?,?,?,CASE WHEN ?='COMPLETED' THEN CURRENT_TIMESTAMP ELSE NULL END)",
            projectId,name,userId,"2099-01-01",due,status,priority,status);
        return jdbc.queryForObject("SELECT id FROM tasks WHERE project_id=? AND name=?",Long.class,projectId,name);
    }
    @Test void boundariesAndCompletionAcrossYear() {
        add("past",date.minusDays(1),"HIGH","NOT_STARTED"); add("today",date,"MEDIUM","IN_PROGRESS");
        add("tomorrow",date.plusDays(1),"LOW","NOT_STARTED"); add("seven",date.plusDays(7),null,"NOT_STARTED");
        add("eight",date.plusDays(8),"HIGH","NOT_STARTED");
        add("done past",date.minusDays(1),"HIGH","COMPLETED"); add("done today",date,"HIGH","COMPLETED"); add("done future",date.plusDays(1),"HIGH","COMPLETED");
        var c=mapper.countDue(date,date.plusDays(7),userId);
        assertEquals(4,c.all()); assertEquals(1,c.overdue()); assertEquals(1,c.today()); assertEquals(2,c.upcoming());
        assertEquals(List.of("past","today","tomorrow","seven"),mapper.dueTasks(date,date.plusDays(7),userId,"all").stream().map(t->t.name()).toList());
        assertEquals(5,mapper.countMine(userId)); assertEquals(5,mapper.myTasks(userId).size());
        assertEquals(1,mapper.dueTasks(date,date.plusDays(7),userId,"overdue").size());
        assertEquals(1,mapper.dueTasks(date,date.plusDays(7),userId,"today").size());
        assertEquals(2,mapper.dueTasks(date,date.plusDays(7),userId,"upcoming").size());
    }
    @Test void priorityOrderLimitAndNullUnchanged() {
        long low=add("low",date,"LOW","NOT_STARTED"); long n1=add("null1",date,null,"NOT_STARTED");
        long medium=add("medium",date,"MEDIUM","NOT_STARTED"); long high1=add("high1",date,"HIGH","NOT_STARTED");
        long n2=add("null2",date,null,"NOT_STARTED"); long high2=add("high2",date,"HIGH","NOT_STARTED");
        add("earlier low",date.minusDays(1),"LOW","NOT_STARTED");
        var rows=mapper.dueTasks(date,date.plusDays(7),userId,"all");
        assertEquals(7,mapper.countDue(date,date.plusDays(7),userId).all()); assertEquals(5,rows.size());
        assertEquals(List.of("earlier low","high1","high2","null1","medium"),rows.stream().map(t->t.name()).toList());
        assertTrue(high1<high2 && n1<medium && medium<n2 && low<n1);
        assertEquals("中",rows.get(3).getPriorityLabel());
        assertNull(jdbc.queryForObject("SELECT priority FROM tasks WHERE id=?",String.class,n1));
        assertEquals(7,mapper.countMine(userId)); assertEquals(rows.stream().map(t->t.id()).toList(),mapper.myTasks(userId).stream().map(t->t.id()).toList());
    }
    @Test void emptyAssigneeHasZeroCounts() {
        assertEquals(0,mapper.countDue(date,date.plusDays(7),userId).all());
        assertTrue(mapper.dueTasks(date,date.plusDays(7),userId,"all").isEmpty());
        assertEquals(0,mapper.countMine(userId)); assertTrue(mapper.myTasks(userId).isEmpty());
    }
    @Test void oneAndFiveRowsAndSameNameUsersRemainSeparate() {
        jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES (?,?,?,?)", "dash-other", "同姓同名", "x", "USER");
        long other=jdbc.queryForObject("SELECT id FROM users WHERE username='dash-other'",Long.class);
        add("one",date,"HIGH","NOT_STARTED");
        assertEquals(1,mapper.countDue(date,date.plusDays(7),userId).all());
        assertEquals(1,mapper.dueTasks(date,date.plusDays(7),userId,"all").size());
        assertEquals(1,mapper.countMine(userId)); assertEquals(1,mapper.myTasks(userId).size());
        assertEquals(0,mapper.countDue(date,date.plusDays(7),other).all());
        for (int i=0;i<4;i++) add("more"+i,date,"LOW","NOT_STARTED");
        sqlSession.clearCache();
        assertEquals(5,mapper.countDue(date,date.plusDays(7),userId).all());
        assertEquals(5,mapper.dueTasks(date,date.plusDays(7),userId,"all").size());
        assertEquals(5,mapper.countMine(userId)); assertEquals(5,mapper.myTasks(userId).size());
        assertTrue(mapper.userOptions().stream().anyMatch(u->u.id().equals(other) && u.name().equals("同姓同名")));
    }
    @Test void projectOrderAndLimit() {
        for (int i=0;i<6;i++) jdbc.update("INSERT INTO projects(name,manager_id,start_date,due_date,status) VALUES (?,?,?,?,?)", "early "+i,userId,"1900-01-01","1900-01-02","NOT_STARTED");
        var expected=jdbc.queryForList("SELECT id FROM projects WHERE name LIKE 'early %' ORDER BY due_date,id LIMIT 5",Long.class);
        var rows=mapper.projectRows();
        assertEquals(5,rows.size()); assertEquals(expected,rows.stream().map(p->p.id()).toList());
        assertTrue(rows.stream().allMatch(p->p.isNoTasks() && p.getProgress()==0));
    }
    @Test void monthBoundaryAndAllIsUnion() {
        var month=LocalDate.of(2099,11,30);
        add("before month",month.minusDays(1),"LOW","NOT_STARTED");
        add("month day",month,"MEDIUM","IN_PROGRESS");
        add("next month",month.plusDays(1),"HIGH","NOT_STARTED");
        add("next month seven",month.plusDays(7),null,"NOT_STARTED");
        add("next month eight",month.plusDays(8),"HIGH","NOT_STARTED");
        var c=mapper.countDue(month,month.plusDays(7),userId);
        assertEquals(c.overdue()+c.today()+c.upcoming(),c.all());
        var all=mapper.dueTasks(month,month.plusDays(7),userId,"all").stream().map(t->t.id()).toList();
        var union=new java.util.HashSet<Long>();
        for (String tab:List.of("overdue","today","upcoming")) mapper.dueTasks(month,month.plusDays(7),userId,tab).forEach(t->assertTrue(union.add(t.id())));
        assertEquals(union,new java.util.HashSet<>(all)); assertEquals(4,all.size());
    }
    @Test void eachTabCountsAllBeforeLimitAndAssigneeAndDateAreCombined() {
        jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES (?,?,?,?)", "dash-other", "同姓同名", "x", "USER");
        long other=jdbc.queryForObject("SELECT id FROM users WHERE username='dash-other'",Long.class);
        for (int i=0;i<6;i++) {
            add("past "+i,date.minusDays(1),"LOW","NOT_STARTED");
            add("today "+i,date,"MEDIUM","IN_PROGRESS");
            add("future "+i,date.plusDays(1),"HIGH","NOT_STARTED");
        }
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status) VALUES (?,?,?,?,?,?)",projectId,"other",other,"2099-01-01",date,"NOT_STARTED");
        var mine=mapper.countDue(date,date.plusDays(7),userId); var theirs=mapper.countDue(date,date.plusDays(7),other);
        assertEquals(18,mine.all()); assertEquals(6,mine.overdue()); assertEquals(6,mine.today()); assertEquals(6,mine.upcoming());
        assertEquals(1,theirs.all()); assertEquals(1,theirs.today()); assertEquals(0,theirs.overdue()); assertEquals(0,theirs.upcoming());
        for (String tab:List.of("all","overdue","today","upcoming")) {
            var rows=mapper.dueTasks(date,date.plusDays(7),userId,tab);
            assertEquals(5,rows.size()); assertTrue(rows.stream().allMatch(t->t.assigneeId().equals(userId)));
        }
        assertEquals(List.of("other"),mapper.dueTasks(date,date.plusDays(7),other,"today").stream().map(t->t.name()).toList());
        assertTrue(mapper.dueTasks(date,date.plusDays(7),other,"upcoming").isEmpty());
        assertEquals(18,mapper.countMine(userId)); assertEquals(5,mapper.myTasks(userId).size());
    }
    @Test void priorityLabelsAndOrderForBothSqlLists() {
        add("high",date,"HIGH","NOT_STARTED"); add("null first",date,null,"NOT_STARTED");
        add("medium",date,"MEDIUM","NOT_STARTED"); add("null second",date,null,"NOT_STARTED"); add("low",date,"LOW","NOT_STARTED");
        var due=mapper.dueTasks(date,date.plusDays(7),userId,"all"); var mine=mapper.myTasks(userId);
        assertEquals(List.of("high","null first","medium","null second","low"),due.stream().map(t->t.name()).toList());
        assertEquals(due.stream().map(t->t.id()).toList(),mine.stream().map(t->t.id()).toList());
        assertEquals(List.of("高","中","中","中","低"),due.stream().map(t->t.getPriorityLabel()).toList());
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM tasks WHERE project_id=? AND priority IS NULL",Integer.class,projectId));
    }
    @Test void mineIsUnfinishedAndIndependentOfDueWindowForEachUser() {
        jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES (?,?,?,?)", "dash-admin", "管理者", "x", "ADMIN");
        long admin=jdbc.queryForObject("SELECT id FROM users WHERE username='dash-admin'",Long.class);
        add("user past",date.minusDays(1),"LOW","NOT_STARTED"); add("user far",date.plusDays(8),"HIGH","IN_PROGRESS");
        add("user completed",date,"HIGH","COMPLETED");
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status) VALUES (?,?,?,?,?,?)",projectId,"admin far",admin,"2099-01-01",date.plusDays(8),"NOT_STARTED");
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status) VALUES (?,?,?,?,?,?)",projectId,"admin past",admin,"2099-01-01",date.minusDays(1),"IN_PROGRESS");
        jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status,completed_at) VALUES (?,?,?,?,?,?,CURRENT_TIMESTAMP)",projectId,"admin completed",admin,"2099-01-01",date,"COMPLETED");
        assertEquals(2,mapper.countMine(userId)); assertEquals(2,mapper.countMine(admin));
        assertEquals(List.of("user past","user far"),mapper.myTasks(userId).stream().map(t->t.name()).toList());
        assertEquals(List.of("admin past","admin far"),mapper.myTasks(admin).stream().map(t->t.name()).toList());
        assertTrue(mapper.myTasks(admin).stream().allMatch(t->t.assigneeId().equals(admin)));
        assertTrue(mapper.myTasks(userId).stream().allMatch(t->t.assigneeId().equals(userId)));
        assertEquals(1,mapper.countDue(date,date.plusDays(7),admin).all());
    }
    @Test void projectZeroOneFiveSixAndProgressCalculations() {
        // Only the isolated database is used; the enclosing transaction rolls these changes back.
        jdbc.update("UPDATE projects SET status='COMPLETED'"); sqlSession.clearCache(); assertTrue(mapper.projectRows().isEmpty());
        jdbc.update("UPDATE projects SET status='IN_PROGRESS',start_date='2000-01-01',due_date='2000-12-31' WHERE id=?",projectId); sqlSession.clearCache();
        assertEquals(1,mapper.projectRows().size());
        for(int i=0;i<4;i++) jdbc.update("INSERT INTO projects(name,manager_id,start_date,due_date,status) VALUES (?,?,?,?,?)","limit "+i,userId,"2000-01-01","2001-01-01","NOT_STARTED");
        for(int i=0;i<4;i++) jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status) VALUES (?,?,?,?,?,?)",projectId,"progress "+i,userId,"2000-01-01","2000-12-31","NOT_STARTED");
        sqlSession.clearCache(); var unfinished=mapper.projectRows().get(0); assertEquals(4,unfinished.totalTasks()); assertEquals(0,unfinished.completedTasks()); assertEquals(0,unfinished.getProgress());
        jdbc.update("UPDATE tasks SET status='COMPLETED',completed_at=CURRENT_TIMESTAMP WHERE project_id=? AND name IN ('progress 0','progress 1')",projectId);
        sqlSession.clearCache(); var five=mapper.projectRows(); assertEquals(5,five.size());
        var first=five.get(0); assertEquals(projectId,first.id()); assertEquals(4,first.totalTasks()); assertEquals(2,first.completedTasks()); assertEquals(50,first.getProgress());
        jdbc.update("INSERT INTO projects(name,manager_id,start_date,due_date,status) VALUES (?,?,?,?,?)","limit last",userId,"2000-01-01","2002-01-01","IN_PROGRESS");
        sqlSession.clearCache(); assertEquals(five.stream().map(p->p.id()).toList(),mapper.projectRows().stream().map(p->p.id()).toList());
    }
    @Test void zeroStatusCategoriesAndDueCountsAreZero() {
        jdbc.update("UPDATE tasks SET status='COMPLETED', completed_at=COALESCE(completed_at,CURRENT_TIMESTAMP)");
        jdbc.update("UPDATE projects SET status='COMPLETED'"); sqlSession.clearCache();
        var p=projects.countByStatus(); var t=tasks.countByStatus(); var c=mapper.countDue(date,date.plusDays(7),null);
        assertEquals(0,p.notStarted()); assertEquals(0,p.inProgress()); assertEquals(p.total(),p.completed());
        assertEquals(0,t.notStarted()); assertEquals(0,t.inProgress()); assertEquals(t.total(),t.completed());
        assertEquals(0,c.all()); assertEquals(0,c.overdue()); assertEquals(0,c.today()); assertEquals(0,c.upcoming());
        assertTrue(mapper.projectRows().isEmpty()); assertTrue(mapper.dueTasks(date,date.plusDays(7),null,"all").isEmpty());
    }
    @Test void projectProgressIncludesEmptyAndDoesNotChangeStatus() {
        jdbc.update("UPDATE projects SET start_date='2000-01-01', due_date='2000-12-31' WHERE id=?",projectId);
        var empty=mapper.projectRows().stream().filter(p->p.id().equals(projectId)).findFirst().orElseThrow();
        assertTrue(empty.isNoTasks()); assertEquals(0,empty.getProgress());
        for (int i=0;i<3;i++) jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status,completed_at) VALUES (?,?,?,?,?,?,CASE WHEN ?='COMPLETED' THEN CURRENT_TIMESTAMP ELSE NULL END)", projectId,"project task "+i,userId,"2000-01-01","2000-12-31",i==0?"COMPLETED":"NOT_STARTED",i==0?"COMPLETED":"NOT_STARTED");
        sqlSession.clearCache();
        var partial=mapper.projectRows().stream().filter(p->p.id().equals(projectId)).findFirst().orElseThrow();
        assertEquals  (3,partial.totalTasks()); assertEquals(1,partial.completedTasks()); assertEquals(33,partial.getProgress());
        jdbc.update("UPDATE tasks SET status='COMPLETED', completed_at=CURRENT_TIMESTAMP WHERE project_id=?",projectId);
        sqlSession.clearCache();
        var complete=mapper.projectRows().stream().filter(p->p.id().equals(projectId)).findFirst().orElseThrow();
        assertEquals(100,complete.getProgress()); assertEquals("IN_PROGRESS",complete.status());
        assertEquals("IN_PROGRESS",jdbc.queryForObject("SELECT status FROM projects WHERE id=?",String.class,projectId));
        jdbc.update("UPDATE projects SET status='COMPLETED' WHERE id=?",projectId);
        sqlSession.clearCache();
        assertTrue(mapper.projectRows().stream().noneMatch(p->p.id().equals(projectId)));
    }
}
