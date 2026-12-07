package com.kumitate.mapper;

import com.kumitate.model.Project;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProjectMapper {
    com.kumitate.dto.StatusCounts countByStatus();
    List<Project> findAll();
    List<Project> findFiltered(@Param("completion") String completion, @Param("status") String status);
    List<Project> findWithConditions(@Param("completion") String completion, @Param("status") String status, @Param("client") String client, @Param("managerId") Long managerId);
    List<String> findClientNames();
    String findClientRepresentative(@Param("client") String client);
    Project findById(@Param("id") Long id);
    int insert(Project project);
    Project findByIdForUpdate(@Param("id") Long id);
    int update(Project project);
    int delete(@Param("id") Long id);

}
