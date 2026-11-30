package com.kumitate.security;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

public class KumitateUser extends User {
    private final String displayName;
    private final String role;
    private final Long id;
    private final String credentialFingerprint;
    private final long revision;
    public KumitateUser(com.kumitate.model.User user) {
        this(user, 0);
    }
    public KumitateUser(com.kumitate.model.User user, long revision) {
        super(user.getUsername(), user.getPasswordHash(), AuthorityUtils.createAuthorityList("ROLE_" + user.getRole()));
        this.displayName = user.getName();
        this.role = user.getRole();
        this.id = user.getId();
        this.credentialFingerprint = fingerprint(user.getPasswordHash());
        this.revision = revision;
    }
    public String getDisplayName() { return displayName; }
    public Long getId() { return id; }
    public String getRole() { return role; }
    public long getRevision() { return revision; }
    public boolean hasSameCredentials(com.kumitate.model.User user) {
        return user != null && getUsername().equals(user.getUsername()) && role.equals(user.getRole())
                && credentialFingerprint.equals(fingerprint(user.getPasswordHash()));
    }
    private static String fingerprint(String value) {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            return java.util.HexFormat.of().formatHex(digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
    public String getRoleLabel() { return "ADMIN".equals(role) ? "管理者" : "一般ユーザー"; }
}
