package com.kumitate.mapper;

import com.kumitate.dto.DashboardData.*;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DashboardMapper {
    DueCounts countDue(@Param("date") LocalDate date, @Param("end") LocalDate end, @Param("assignee") Long assignee);
    List<TaskRow> dueTasks(@Param("date") LocalDate date, @Param("end") LocalDate end, @Param("assignee") Long assignee, @Param("due") String due);
    long countMine(@Param("userId") Long userId);
    List<TaskRow> myTasks(@Param("userId") Long userId);
    List<ProjectRow> projectRows();
    List<UserOption> userOptions();
}
