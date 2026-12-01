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
    @Test void inclusiveDatesAcrossYearAndWindows() {
        Project p = new Project(); p.setStartDate(date("2026-12-01")); p.setDueDate(date("2027-04-01"));
        var c = GanttChart.create(p, List.of(task("2026-12-31", "2027-01-01"), task("2026-12-01", "2026-12-01"), task("2027-02-27", "2027-03-02")), 0, date("2027-01-01"));
        assertEquals(90, c.days().size()); assertEquals(2, c.pages());
        assertEquals(30, c.rows().get(0).offset()); assertEquals(2, c.rows().get(0).length());
        assertEquals(0, c.rows().get(1).offset()); assertEquals(1, c.rows().get(1).length());
        assertEquals(2, c.rows().get(2).length()); assertEquals(31, c.todayOffset());
        var next = GanttChart.create(p, List.of(task("2027-02-27", "2027-03-02"), task("2027-04-01", "2027-04-01")), 99, date("2026-12-01"));
        assertEquals(1, next.page()); assertEquals(2, next.rows().get(0).length()); assertEquals(1, next.rows().get(1).length()); assertNull(next.todayOffset());
    }
    @Test void emptyAndVeryLongProjectStayBounded() {
        Project p = new Project(); p.setStartDate(date("1000-01-01")); p.setDueDate(date("9999-12-31"));
        var c = GanttChart.create(p, List.of(), -1, date("2026-01-01"));
        assertEquals(90, c.days().size()); assertTrue(c.rows().isEmpty()); assertTrue(c.pages() > 1);
    }
}
