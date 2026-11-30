package com.kumitate.service;

import com.kumitate.mapper.UserMapper;
import com.kumitate.security.KumitateUser;
import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class KumitateUserDetailsService implements UserDetailsService {
    private final UserMapper users;
    public KumitateUserDetailsService(UserMapper users) { this.users = users; }
    @Override
    public UserDetails loadUserByUsername(String username) {
        var user = users.findByUsername(username.strip().toLowerCase(Locale.ROOT));
        if (user == null || !("ADMIN".equals(user.getRole()) || "USER".equals(user.getRole()))) {
            throw new UsernameNotFoundException("Authentication failed");
        }
        return new KumitateUser(user);
    }
}
