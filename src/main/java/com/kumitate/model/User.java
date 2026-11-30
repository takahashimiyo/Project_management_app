package com.kumitate.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class User {
    private Long id;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }

    private String username;
    public String getUsername() { return username; }
    public void setUsername(String value) { this.username = value; }

    private String name;
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }

    private String email;
    public String getEmail() { return email; }
    public void setEmail(String value) { this.email = value; }

    private String passwordHash;
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String value) { this.passwordHash = value; }

    private String role;
    public String getRole() { return role; }
    public void setRole(String value) { this.role = value; }

    private LocalDateTime createdAt;
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }

    private LocalDateTime updatedAt;
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }

    private Long createdBy;
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long value) { this.createdBy = value; }

    private Long updatedBy;
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long value) { this.updatedBy = value; }

}
