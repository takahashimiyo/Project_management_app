package com.kumitate.mapper;

import com.kumitate.model.User;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {
    List<User> findAll();
    User findById(@Param("id") Long id);
    User findByUsername(@Param("username") String username);
    List<User> lockAllUsers();
    int insert(User user);
    int update(User user);
    int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash, @Param("actorId") Long actorId);
    int delete(@Param("id") Long id);
    int countAssignments(@Param("id") Long id);
}
