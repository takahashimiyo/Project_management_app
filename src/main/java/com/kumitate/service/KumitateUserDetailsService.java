package com.kumitate.service;

import com.kumitate.mapper.UserMapper;
import com.kumitate.security.KumitateUser;
import com.kumitate.security.AccountRevisions;
import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class KumitateUserDetailsService implements UserDetailsService {
    private final UserMapper users;
    private final AccountRevisions revisions;
    public KumitateUserDetailsService(UserMapper users, AccountRevisions revisions) { this.users = users; this.revisions = revisions; }
    @Override
    public UserDetails loadUserByUsername(String username) {
        var user = users.findByUsername(username.strip().toLowerCase(Locale.ROOT));
        if (user == null || !("ADMIN".equals(user.getRole()) || "USER".equals(user.getRole()))) {
            throw new UsernameNotFoundException("Authentication failed");
        }
        return new KumitateUser(user, revisions.current(user.getId()));
    }
}
