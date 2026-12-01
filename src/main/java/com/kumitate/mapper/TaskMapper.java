package com.kumitate.mapper;

import com.kumitate.model.Task;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TaskMapper {
    List<Task> findAll();
    Task findById(@Param("id") Long id);
    List<Task> findByProjectId(@Param("projectId") Long projectId);
    void insert(Task task);
}
