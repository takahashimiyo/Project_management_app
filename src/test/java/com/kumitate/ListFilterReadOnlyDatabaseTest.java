package com.kumitate;

import com.kumitate.mapper.DashboardMapper;
import com.kumitate.mapper.ProjectMapper;
import com.kumitate.mapper.TaskMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest @Transactional(readOnly=true)
@EnabledIfEnvironmentVariable(named="KUMITATE_DB_TEST",matches="true")
class ListFilterReadOnlyDatabaseTest {
    @Autowired ProjectMapper projects;
    @Autowired TaskMapper tasks;
    @Autowired DashboardMapper dashboard;

    @Test void dashboardAndListsAgreeOnCurrentDatabaseAndDate() {
        var date=LocalDate.now(ZoneId.of("Asia/Tokyo"));
        var end=date.plusDays(7);
        var projectCounts=projects.countByStatus();
        var taskCounts=tasks.countByStatus();
        assertEquals(projectCounts.total(),projects.findFiltered(null,null).size());
        assertEquals(projectCounts.inProgress(),projects.findFiltered(null,"IN_PROGRESS").size());
        assertEquals(projectCounts.notStarted()+projectCounts.inProgress(),projects.findFiltered("incomplete",null).size());
        assertEquals(taskCounts.total(),tasks.findFiltered(null,null,null,null,date,end).size());
        assertEquals(taskCounts.notStarted()+taskCounts.inProgress(),tasks.findFiltered("incomplete",null,null,null,date,end).size());
        for (String status : new String[]{"NOT_STARTED","IN_PROGRESS","COMPLETED"}) {
            long expected=switch (status) {case "NOT_STARTED" -> taskCounts.notStarted(); case "IN_PROGRESS" -> taskCounts.inProgress(); default -> taskCounts.completed();};
            assertEquals(expected,tasks.findFiltered(null,status,null,null,date,end).size());
        }
        for (var option : dashboard.userOptions()) compareDue(option.id(),date,end);
        compareDue(null,date,end);
    }
    private void compareDue(Long user, LocalDate date, LocalDate end) {
        var c=dashboard.countDue(date,end,user);
        assertEquals(c.all(),tasks.findFiltered("incomplete",null,user,"through7",date,end).size());
        assertEquals(c.overdue(),tasks.findFiltered("incomplete",null,user,"overdue",date,end).size());
        assertEquals(c.today(),tasks.findFiltered("incomplete",null,user,"today",date,end).size());
        assertEquals(c.upcoming(),tasks.findFiltered("incomplete",null,user,"upcoming",date,end).size());
        if (user!=null) assertEquals(dashboard.countMine(user),tasks.findFiltered("incomplete",null,user,null,date,end).size());
    }
}
