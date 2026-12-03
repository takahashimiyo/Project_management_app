package com.kumitate.mapper;

import com.kumitate.model.Task;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TaskMapper {
    com.kumitate.dto.StatusCounts countByStatus();
    List<Task> findAll();
    List<Task> findFiltered(@Param("completion") String completion, @Param("status") String status,
                           @Param("assignee") Long assignee, @Param("due") String due,
                           @Param("date") java.time.LocalDate date, @Param("end") java.time.LocalDate end);
    Task findById(@Param("id") Long id);
    Task findByIdForUpdate(@Param("id") Long id);
    List<Task> findByProjectId(@Param("projectId") Long projectId);
    void insert(Task task);
    int update(Task task);
    int delete(@Param("id") Long id);
}
