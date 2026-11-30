package com.kumitate.security;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

public class KumitateUser extends User {
    private final String displayName;
    private final String role;
    private final Long id;
    public KumitateUser(com.kumitate.model.User user) {
        super(user.getUsername(), user.getPasswordHash(), AuthorityUtils.createAuthorityList("ROLE_" + user.getRole()));
        this.displayName = user.getName();
        this.role = user.getRole();
        this.id = user.getId();
    }
    public String getDisplayName() { return displayName; }
    public Long getId() { return id; }
    public String getRoleLabel() { return "ADMIN".equals(role) ? "管理者" : "一般ユーザー"; }
}
