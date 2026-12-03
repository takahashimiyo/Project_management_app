package com.kumitate.service;

import com.kumitate.dto.DashboardData.*;
import com.kumitate.dto.StatusCounts;
import com.kumitate.mapper.*;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class DashboardServiceTest {
    @Test void tokyoDateAndAssigneeAreIndependentFromOtherSections() {
        var projects=mock(ProjectMapper.class); var tasks=mock(TaskMapper.class); var mapper=mock(DashboardMapper.class);
        var counts=new StatusCounts(0,0,0,0); var due=new DueCounts(0,0,0,0);
        when(projects.countByStatus()).thenReturn(counts); when(tasks.countByStatus()).thenReturn(counts);
        when(mapper.userOptions()).thenReturn(List.of(new UserOption(1L,"同名"),new UserOption(2L,"同名")));
        when(mapper.countDue(any(),any(),any())).thenReturn(due);
        var service=new DashboardService(projects,tasks,mapper,Clock.fixed(Instant.parse("2026-12-31T15:30:00Z"),ZoneOffset.UTC));
        var result=service.getDashboard(1L,"today","2");
        assertEquals(LocalDate.of(2027,1,1),result.date());
        verify(mapper).countDue(result.date(),result.date().plusDays(7),null);
        verify(mapper).countDue(result.date(),result.date().plusDays(7),2L);
        verify(mapper).dueTasks(result.date(),result.date().plusDays(7),2L,"today");
        verify(mapper).myTasks(1L); verify(mapper).countMine(1L); verify(mapper).projectRows();
        assertThrows(IllegalArgumentException.class,()->service.getDashboard(1L,"all","3"));
    }
    @Test void assigneeChangesOnlyDueSectionAndUsesOneDate() {
        var projects=mock(ProjectMapper.class); var tasks=mock(TaskMapper.class); var mapper=mock(DashboardMapper.class);
        var projectCounts=new StatusCounts(4,1,3,0); var taskCounts=new StatusCounts(9,3,2,4);
        var overall=new DueCounts(7,2,1,4); var person=new DueCounts(2,1,0,1);
        var today=LocalDate.of(2027,1,1); var end=today.plusDays(7);
        when(projects.countByStatus()).thenReturn(projectCounts); when(tasks.countByStatus()).thenReturn(taskCounts);
        when(mapper.userOptions()).thenReturn(List.of(new UserOption(1L,"同名"),new UserOption(2L,"同名")));
        when(mapper.countDue(today,end,null)).thenReturn(overall); when(mapper.countDue(today,end,1L)).thenReturn(person);
        when(mapper.countDue(today,end,2L)).thenReturn(new DueCounts(0,0,0,0));
        var my=new TaskRow(4L,"mine",1L,"p",1L,"u",today,"IN_PROGRESS",null);
        var row=new ProjectRow(1L,"p",1L,"u",today,"IN_PROGRESS",1,0);
        when(mapper.countMine(1L)).thenReturn(1L); when(mapper.myTasks(1L)).thenReturn(List.of(my)); when(mapper.projectRows()).thenReturn(List.of(row));
        var service=new DashboardService(projects,tasks,mapper,Clock.fixed(Instant.parse("2026-12-31T15:30:00Z"),ZoneOffset.UTC));
        var all=service.getDashboard(1L,"today","all");
        var me=service.getDashboard(1L,"today","me");
        var other=service.getDashboard(1L,"today","2");
        assertEquals(overall,all.dueCounts()); assertEquals(person,me.dueCounts()); assertEquals(0,other.dueCounts().all());
        for (var d : List.of(all,me,other)) {
            assertEquals(today,d.date()); assertEquals(overall,d.summaryDue()); assertEquals(projectCounts,d.projects()); assertEquals(taskCounts,d.tasks());
            assertEquals(1,d.myCount()); assertEquals(List.of(my),d.myTasks()); assertEquals(List.of(row),d.projectRows());
        }
        verify(mapper).dueTasks(today,end,null,"today"); verify(mapper).dueTasks(today,end,1L,"today"); verify(mapper).dueTasks(today,end,2L,"today");
        verify(mapper,times(3)).myTasks(1L); verify(mapper,times(3)).countMine(1L);
        assertThrows(IllegalArgumentException.class,()->service.getDashboard(1L,"all","999"));
    }
    @Test void emptyStateAndPriorityLabelsAreSafe() {
        var zero=new StatusCounts(0,0,0,0);
        assertEquals(0,zero.getNotStartedPercent()); assertEquals(0,zero.getInProgressPercent()); assertEquals(0,zero.getCompletedPercent());
        var date=LocalDate.of(2026,2,28);
        for (var entry : java.util.Map.of("HIGH","高","MEDIUM","中","LOW","低").entrySet()) {
            assertEquals(entry.getValue(),new TaskRow(1L,"t",1L,"p",1L,"u",date,"NOT_STARTED",entry.getKey()).getPriorityLabel());
        }
        assertEquals("中",new TaskRow(1L,"t",1L,"p",1L,"u",date,"NOT_STARTED",null).getPriorityLabel());
    }
}
