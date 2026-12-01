package com.kumitate.dto;

import com.kumitate.model.Project;
import com.kumitate.model.Task;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.ArrayList;

/** A bounded, inclusive window of a project's schedule. */
public record GanttChart(LocalDate start, LocalDate end, int page, int pages,
                         List<LocalDate> days, List<Month> months, List<Row> rows, Long todayOffset) {
    public record Month(LocalDate first, long length) {}
    public record Row(Task task, long offset, long length) {}
    public static GanttChart create(Project project, List<Task> tasks, int requestedPage, LocalDate today) {
        if (project.getStartDate() == null || project.getDueDate() == null || project.getDueDate().isBefore(project.getStartDate()) ||
            tasks.stream().anyMatch(t -> t.getStartDate() == null || t.getDueDate() == null || t.getStartDate().isBefore(project.getStartDate()) || t.getDueDate().isAfter(project.getDueDate()) || t.getDueDate().isBefore(t.getStartDate()) || !List.of("NOT_STARTED", "IN_PROGRESS", "COMPLETED").contains(t.getStatus())))
            throw new IllegalStateException("Invalid schedule data");
        long total = ChronoUnit.DAYS.between(project.getStartDate(), project.getDueDate()) + 1;
        int pages = Math.toIntExact((total + 89) / 90);
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        LocalDate start = project.getStartDate().plusDays((long) page * 90);
        LocalDate end = start.plusDays(Math.min(90, total - (long) page * 90) - 1);
        List<LocalDate> days = start.datesUntil(end.plusDays(1)).toList();
        List<Month> months = new ArrayList<>();
        for (LocalDate first = start; !first.isAfter(end);) {
            LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
            if (last.isAfter(end)) last = end;
            months.add(new Month(first, ChronoUnit.DAYS.between(first, last) + 1));
            first = last.plusDays(1);
        }
        List<Row> rows = tasks.stream().map(t -> {
            LocalDate first = t.getStartDate().isBefore(start) ? start : t.getStartDate();
            LocalDate last = t.getDueDate().isAfter(end) ? end : t.getDueDate();
            return new Row(t, last.isBefore(first) ? 0 : ChronoUnit.DAYS.between(start, first),
                    last.isBefore(first) ? 0 : ChronoUnit.DAYS.between(first, last) + 1);
        }).toList();
        Long todayOffset = today.isBefore(start) || today.isAfter(end) ? null : ChronoUnit.DAYS.between(start, today);
        return new GanttChart(start, end, page, pages, days, months, rows, todayOffset);
    }
}
