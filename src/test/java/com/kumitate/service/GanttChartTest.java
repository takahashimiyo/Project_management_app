package com.kumitate.service;

import com.kumitate.dto.GanttChart;
import com.kumitate.model.Project;
import com.kumitate.model.Task;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GanttChartTest {
    private LocalDate date(String s) { return LocalDate.parse(s); }
    private Task task(String start, String end) { Task t = new Task(); t.setStartDate(date(start)); t.setDueDate(date(end)); t.setStatus("NOT_STARTED"); return t; }
    @Test void inclusiveFullPeriodAcrossYearAndFormerBoundary() {
        Project p = new Project(); p.setStartDate(date("2026-12-01")); p.setDueDate(date("2027-04-01"));
        var c = GanttChart.create(p, List.of(task("2026-12-31", "2027-01-01"), task("2026-12-01", "2026-12-01"), task("2027-02-27", "2027-03-02"), task("2027-04-01", "2027-04-01")), date("2027-01-01"));
        assertEquals(122, c.days().size());
        assertEquals(30, c.rows().get(0).offset()); assertEquals(2, c.rows().get(0).length());
        assertEquals(0, c.rows().get(1).offset()); assertEquals(1, c.rows().get(1).length());
        assertEquals(88, c.rows().get(2).offset()); assertEquals(4, c.rows().get(2).length());
        assertEquals(121, c.rows().get(3).offset()); assertEquals(31, c.todayOffset());
        assertNull(GanttChart.create(p, List.of(), date("2027-04-02")).todayOffset());
    }
    @Test void leapYearAndPartialMonths() {
        Project p = new Project(); p.setStartDate(date("2024-02-28")); p.setDueDate(date("2024-03-02"));
        var c = GanttChart.create(p, List.of(task("2024-02-28", "2024-03-02")), date("2024-02-29"));
        assertEquals(4, c.days().size()); assertEquals(2, c.months().get(0).length());
        assertEquals(2, c.months().get(1).length()); assertEquals(4, c.rows().get(0).length());
    }
    @Test void filterKeepsFullAxisOffsetsAndValidatesAllTasks() {
        Project p = new Project(); p.setStartDate(date("2026-12-30")); p.setDueDate(date("2027-01-03"));
        Task a=task("2026-12-31","2027-01-01"); a.setAssigneeId(1L);
        Task b=task("2027-01-02","2027-01-03"); b.setAssigneeId(2L);
        var full=GanttChart.create(p,List.of(a,b),date("2027-01-01"));
        var selected=full.withAssignee(2L);
        assertEquals(full.days(),selected.days()); assertEquals(full.months(),selected.months());
        assertEquals(full.todayOffset(),selected.todayOffset()); assertEquals(1,selected.rows().size());
        assertEquals(3,selected.rows().get(0).offset()); assertEquals(2,selected.rows().get(0).length());
        assertTrue(full.withAssignee(99L).rows().isEmpty());
        b.setDueDate(date("2027-01-04"));
        assertThrows(IllegalStateException.class,()->GanttChart.create(p,List.of(a,b),date("2027-01-01")));
    }
}
