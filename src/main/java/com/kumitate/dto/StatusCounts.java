package com.kumitate.dto;

public record StatusCounts(long total, long notStarted, long inProgress, long completed) {
    public double getNotStartedPercent() { return percent(notStarted); }
    public double getInProgressPercent() { return percent(inProgress); }
    public double getCompletedPercent() { return percent(completed); }
    private double percent(long count) { return total == 0 ? 0 : 100.0 * count / total; }
}
