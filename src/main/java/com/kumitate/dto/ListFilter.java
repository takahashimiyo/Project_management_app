package com.kumitate.dto;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;

/** Validated public list parameters; null means no condition. */
public record ListFilter(String completion, String status, String assignee, String due) {
    private static final Set<String> STATUSES = Set.of("NOT_STARTED", "IN_PROGRESS", "COMPLETED");
    private static final Set<String> DUES = Set.of("overdue", "today", "upcoming", "through7");

    public static ListFilter from(HttpServletRequest request, boolean task) {
        String completion = single(request, "completion"), status = single(request, "status");
        String assignee = task ? single(request, "assignee") : null;
        String due = task ? single(request, "due") : null;
        if ((completion != null && !completion.equals("incomplete")) ||
            (status != null && !STATUSES.contains(status)) || (completion != null && status != null) ||
            (due != null && !DUES.contains(due)) || (due != null && "COMPLETED".equals(status)) ||
            (assignee != null && !assignee.matches("me|[1-9][0-9]{0,18}"))) throw new IllegalArgumentException();
        if (assignee != null && !assignee.equals("me")) {
            try { Long.parseLong(assignee); } catch (NumberFormatException ex) { throw new IllegalArgumentException(); }
        }
        return new ListFilter(completion, status, assignee, due);
    }
    private static String single(HttpServletRequest request, String name) {
        String[] values = request.getParameterValues(name);
        if (values == null) return null;
        if (values.length != 1 || values[0].isEmpty()) throw new IllegalArgumentException();
        return values[0];
    }
    public String selection() { return completion != null ? "incomplete" : status == null ? "" : status; }
    public boolean active() { return completion != null || status != null || assignee != null || due != null; }
    public static ListFilter safeSelections(HttpServletRequest request, boolean task) {
        String c = safe(request, "completion", Set.of("incomplete"));
        String s = safe(request, "status", STATUSES);
        if (c != null && s != null) { c = null; s = null; }
        String d = task ? safe(request, "due", DUES) : null;
        if (d != null && "COMPLETED".equals(s)) s = null;
        String[] a = task ? request.getParameterValues("assignee") : null;
        String assignee = a != null && a.length == 1 && a[0].matches("me|[1-9][0-9]{0,18}") ? a[0] : null;
        return new ListFilter(c, s, assignee, d);
    }
    private static String safe(HttpServletRequest request, String name, Set<String> allowed) {
        String[] values = request.getParameterValues(name);
        return values != null && values.length == 1 && allowed.contains(values[0]) ? values[0] : null;
    }
}
