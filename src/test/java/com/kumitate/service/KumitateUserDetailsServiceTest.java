package com.kumitate.service;

import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KumitateUserDetailsServiceTest {
    @Test void mapsAllowedRolesAndRejectsUnknownRole() {
        var mapper = mock(UserMapper.class);
        var service = new KumitateUserDetailsService(mapper, mock(com.kumitate.security.AccountRevisions.class));
        for (String role : new String[]{"ADMIN", "USER"}) {
            User user = new User(); user.setUsername("member"); user.setName("name"); user.setPasswordHash("unused"); user.setRole(role);
            when(mapper.findByUsername("member")).thenReturn(user);
            var details = service.loadUserByUsername(" MEMBER ");
            assertEquals(1, details.getAuthorities().size());
            assertEquals("ROLE_" + role, details.getAuthorities().iterator().next().getAuthority());
        }
        User invalid = new User(); invalid.setRole("ROLE_ADMIN");
        when(mapper.findByUsername("member")).thenReturn(invalid);
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("member"));
    }
}
