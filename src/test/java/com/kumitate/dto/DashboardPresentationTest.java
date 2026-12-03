package com.kumitate.dto;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardPresentationTest {
    @Test void relativeDatesUseTheSuppliedTokyoBusinessDateAcrossBoundaries() {
        var date = LocalDate.of(2026, 12, 31);
        var counts = new StatusCounts(0, 0, 0, 0);
        var due = new DashboardData.DueCounts(0, 0, 0, 0);
        var dashboard = new DashboardData(date, counts, counts, due, due, List.of(), 0, List.of(), List.of(), List.of(), "all", "all");
        assertEquals("1日超過", dashboard.relativeDue(date.minusDays(1)));
        assertEquals("31日超過", dashboard.relativeDue(LocalDate.of(2026, 11, 30)));
        assertEquals("本日納期", dashboard.relativeDue(date));
        assertEquals("あと1日", dashboard.relativeDue(LocalDate.of(2027, 1, 1)));
        assertEquals("あと7日", dashboard.relativeDue(date.plusDays(7)));
        assertEquals("あと8日", dashboard.relativeDue(date.plusDays(8)));
    }

    @Test void priorityLabelsIncludeNullAsMedium() {
        var date = LocalDate.of(2026, 12, 31);
        assertEquals("高", task(date, "HIGH").getPriorityLabel());
        assertEquals("中", task(date, "MEDIUM").getPriorityLabel());
        assertEquals("中", task(date, null).getPriorityLabel());
        assertEquals("低", task(date, "LOW").getPriorityLabel());
    }

    private DashboardData.TaskRow task(LocalDate date, String priority) {
        return new DashboardData.TaskRow(1L, "タスク", 1L, "案件", 1L, "担当", date, "NOT_STARTED", priority);
    }
}
