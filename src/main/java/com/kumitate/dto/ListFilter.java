package com.kumitate.dto;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;

/** Validated public list parameters; null means no condition. */
public record ListFilter(String completion, String status, String assignee, String due, String client, String manager) {
    public ListFilter(String completion, String status, String assignee, String due) {
        this(completion, status, assignee, due, null, null);
    }
    private static final Set<String> STATUSES = Set.of("NOT_STARTED", "IN_PROGRESS", "COMPLETED");
    private static final Set<String> DUES = Set.of("overdue", "today", "upcoming", "through7");

    public static ListFilter from(HttpServletRequest request, boolean task) {
        String completion = single(request, "completion"), status = single(request, "status");
        String assignee = task ? single(request, "assignee") : null;
        String due = task ? single(request, "due") : null;
        String client = task ? null : single(request, "client");
        String manager = task ? null : single(request, "manager");
        if ((completion != null && !completion.equals("incomplete")) ||
            (status != null && !STATUSES.contains(status)) || (completion != null && status != null) ||
            (due != null && !DUES.contains(due)) || (due != null && "COMPLETED".equals(status)) ||
            !validId(assignee) || !validId(manager) || (client != null && !validClient(client))) throw new IllegalArgumentException();
        return new ListFilter(completion, status, assignee, due, client, manager);
    }
    private static boolean validId(String value) {
        if (value == null || value.equals("me")) return true;
        if (!value.matches("[1-9][0-9]{0,18}")) return false;
        try { Long.parseLong(value); return true; } catch (NumberFormatException ex) { return false; }
    }
    public static boolean validClient(String value) {
        if (value == null || value.codePointCount(0, value.length()) > 100) return false;
        boolean nonSpace = false;
        for (int i = 0; i < value.length();) {
            int cp = value.codePointAt(i);
            if (Character.isISOControl(cp) || Character.getType(cp) == Character.SURROGATE) return false;
            if (!Character.isWhitespace(cp) && !Character.isSpaceChar(cp)) nonSpace = true;
            i += Character.charCount(cp);
        }
        return nonSpace;
    }
    private static String single(HttpServletRequest request, String name) {
        String[] values = request.getParameterValues(name);
        if (values == null) return null;
        if (values.length != 1 || values[0].isEmpty()) throw new IllegalArgumentException();
        return values[0];
    }
    public String selection() { return completion != null ? "incomplete" : status == null ? "" : status; }
    public boolean active() { return completion != null || status != null || assignee != null || due != null || client != null || manager != null; }
    public String exportUrl(String contextPath, boolean task) {
        return exportUrl(contextPath, task, false);
    }
    public String exportUrl(String contextPath, boolean task, boolean excel) {
        var params = new java.util.StringJoiner("&");
        add(params, "completion", completion); add(params, "status", status);
        if (task) { add(params, "assignee", assignee); add(params, "due", due); }
        else { add(params, "client", client); add(params, "manager", manager); }
        String query = params.toString();
        return contextPath + (task ? "/tasks/export" : "/projects/export") + (excel ? ".xlsx" : "") + (query.isEmpty() ? "" : "?" + query);
    }
    private static void add(java.util.StringJoiner params, String name, String value) {
        if (value != null) params.add(name + "=" + java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20"));
    }
    public static ListFilter safeSelections(HttpServletRequest request, boolean task) {
        String c = safe(request, "completion", Set.of("incomplete"));
        String s = safe(request, "status", STATUSES);
        if (c != null && s != null) { c = null; s = null; }
        String d = task ? safe(request, "due", DUES) : null;
        if (d != null && "COMPLETED".equals(s)) s = null;
        String[] a = task ? request.getParameterValues("assignee") : null;
        String assignee = a != null && a.length == 1 && a[0].matches("me|[1-9][0-9]{0,18}") ? a[0] : null;
        String[] clients = task ? null : request.getParameterValues("client");
        String client = clients != null && clients.length == 1 && validClient(clients[0]) ? clients[0] : null;
        String[] managers = task ? null : request.getParameterValues("manager");
        String manager = managers != null && managers.length == 1 && validId(managers[0]) && !managers[0].isEmpty() ? managers[0] : null;
        return new ListFilter(c, s, assignee, d, client, manager);
    }
    private static String safe(HttpServletRequest request, String name, Set<String> allowed) {
        String[] values = request.getParameterValues(name);
        return values != null && values.length == 1 && allowed.contains(values[0]) ? values[0] : null;
    }
}
