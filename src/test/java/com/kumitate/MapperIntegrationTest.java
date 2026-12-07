package com.kumitate;

import com.kumitate.mapper.UserMapper;
import com.kumitate.mapper.ProjectMapper;
import com.kumitate.mapper.TaskMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Properties;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "KUMITATE_DB_TEST", matches = "true")
class MapperIntegrationTest {
    @Autowired UserMapper users;
    @Autowired ProjectMapper projects;
    @Autowired TaskMapper tasks;
    @Autowired com.kumitate.mapper.DashboardMapper dashboard;
    @Autowired DataSource dataSource;

    @Test
    void dashboardReadQueriesMatchIndependentRowsForFixedAndTokyoDates() {
        var rows = tasks.findAll();
        for (LocalDate date : java.util.List.of(LocalDate.of(2026,12,2), LocalDate.now(java.time.ZoneId.of("Asia/Tokyo")))) {
            var unfinished = rows.stream().filter(t -> !"COMPLETED".equals(t.getStatus())).toList();
            for (Long userId : new Long[]{null, 1L, 2L, 3L}) {
                var filtered = unfinished.stream().filter(t -> userId == null || userId.equals(t.getAssigneeId())).toList();
                var counts = dashboard.countDue(date,date.plusDays(7),userId);
                assertEquals(filtered.stream().filter(t -> !t.getDueDate().isAfter(date.plusDays(7))).count(),counts.all());
                assertEquals(filtered.stream().filter(t -> t.getDueDate().isBefore(date)).count(),counts.overdue());
                assertEquals(filtered.stream().filter(t -> t.getDueDate().equals(date)).count(),counts.today());
                assertEquals(filtered.stream().filter(t -> t.getDueDate().isAfter(date) && !t.getDueDate().isAfter(date.plusDays(7))).count(),counts.upcoming());
                if (userId != null) assertEquals(filtered.size(),dashboard.countMine(userId));
            }
        }
        var expected = projects.findAll().stream().filter(p -> !"COMPLETED".equals(p.getStatus())).limit(5).toList();
        var actual = dashboard.projectRows();
        assertEquals(expected.stream().map(p -> p.getId()).toList(),actual.stream().map(p -> p.id()).toList());
        for (var p : actual) {
            var related=tasks.findByProjectId(p.id());
            assertEquals(related.size(),p.totalTasks());
            assertEquals(com.kumitate.service.ProjectService.progress(related),p.getProgress());
        }
    }

    @Test
    void dashboardCountsMatchActualRowsWithoutJoinMultiplication() {
        var p = projects.countByStatus();
        var t = tasks.countByStatus();
        var projectRows = projects.findAll();
        var taskRows = tasks.findAll();
        assertEquals(projectRows.size(), p.total());
        assertEquals(projectRows.stream().filter(row -> row.getStatus().equals("NOT_STARTED")).count(), p.notStarted());
        assertEquals(projectRows.stream().filter(row -> row.getStatus().equals("IN_PROGRESS")).count(), p.inProgress());
        assertEquals(projectRows.stream().filter(row -> row.getStatus().equals("COMPLETED")).count(), p.completed());
        assertEquals(taskRows.size(), t.total());
        assertEquals(taskRows.stream().filter(row -> row.getStatus().equals("NOT_STARTED")).count(), t.notStarted());
        assertEquals(taskRows.stream().filter(row -> row.getStatus().equals("IN_PROGRESS")).count(), t.inProgress());
        assertEquals(taskRows.stream().filter(row -> row.getStatus().equals("COMPLETED")).count(), t.completed());
        assertEquals(0, new com.kumitate.dto.StatusCounts(0, 0, 0, 0).getCompletedPercent());
    }

    @Test
    void readsSampleDataAndVerifiesPasswords() throws Exception {
        assertTrue(users.findAll().stream().map(u -> u.getId()).toList().containsAll(java.util.List.of(1L, 2L, 3L)));
        assertTrue(projects.findAll().stream().map(p -> p.getId()).toList().containsAll(java.util.List.of(1L, 2L)));
        assertTrue(tasks.findAll().stream().map(t -> t.getId()).toList().containsAll(java.util.List.of(1L, 2L, 3L, 4L, 5L)));
        assertEquals("山田 太郎", users.findById(1L).getName());
        assertEquals(users.findByUsername("admin").getId(), users.findByUsername("ADMIN").getId());
        assertEquals("展示会ブース制作", projects.findById(1L).getName());
        assertEquals(LocalDate.of(2026, 11, 23), projects.findById(1L).getStartDate());
        assertEquals(LocalDateTime.of(2026, 11, 24, 17, 0), tasks.findById(1L).getCompletedAt());
        assertNotNull(tasks.findById(1L).getCreatedAt());
        assertTrue(tasks.findByProjectId(1L).stream().map(t -> t.getId()).toList().containsAll(java.util.List.of(1L, 2L, 3L, 4L)));
        assertTrue(tasks.findByProjectId(2L).stream().anyMatch(t -> t.getId().equals(5L)));
        Properties passwords = new Properties();
        String credentialFile;
        try (var connection = dataSource.getConnection()) {
            credentialFile = "kumitate_test".equals(connection.getCatalog()) ? ".env.test-credentials" : ".env.dev-credentials";
        }
        try (var reader = Files.newBufferedReader(Path.of(credentialFile))) { passwords.load(reader); }
        var encoder = new BCryptPasswordEncoder();
        for (String username : new String[]{"admin", "staff01", "staff02"}) {
            String password = passwords.getProperty(username);
            String hash = users.findByUsername(username).getPasswordHash();
            assertTrue(encoder.matches(password, hash));
            int letter = -1;
            for (int i = 0; i < password.length(); i++) {
                if (Character.isLetter(password.charAt(i))) { letter = i; break; }
            }
            assertTrue(letter >= 0);
            char original = password.charAt(letter);
            char changed = Character.isUpperCase(original) ? Character.toLowerCase(original) : Character.toUpperCase(original);
            String changedCase = password.substring(0, letter) + changed + password.substring(letter + 1);
            assertFalse(encoder.matches(changedCase, hash));
        }
        String previousCredentialFile = credentialFile.equals(".env.test-credentials")
            ? ".env.test-credentials.previous" : ".env.dev-credentials.previous";
        if (Files.exists(Path.of(previousCredentialFile))) {
            Properties old = new Properties();
            try (var reader = Files.newBufferedReader(Path.of(previousCredentialFile))) { old.load(reader); }
            for (String username : new String[]{"admin", "staff01", "staff02"}) {
                assertFalse(encoder.matches(old.getProperty(username), users.findByUsername(username).getPasswordHash()));
            }
        }
    }

    @Test
    void databaseRejectsInvalidDataWithoutChangingExistingRows() throws Exception {
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            try {
                assertThrows(SQLException.class, () -> statement.executeUpdate("INSERT INTO users (username,name,password_hash,role) VALUES ('admin','test','hash','USER')"));
                assertThrows(SQLException.class, () -> statement.executeUpdate("INSERT INTO users (username,name,password_hash,role) VALUES ('test-invalid-role','test','hash','INVALID')"));
                assertThrows(SQLException.class, () -> statement.executeUpdate("INSERT INTO projects (name,manager_id,start_date,due_date) VALUES ('test',-1,'2026-01-01','2026-01-02')"));
                assertThrows(SQLException.class, () -> statement.executeUpdate("INSERT INTO projects (name,manager_id,start_date,due_date) VALUES ('test',1,'2026-01-02','2026-01-01')"));
            } finally {
                connection.rollback();
            }
        }
    }
}
