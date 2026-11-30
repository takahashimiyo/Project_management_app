package com.kumitate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

// This test refuses to run outside the isolated database. Every change is rolled back.
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "KUMITATE_CONSTRAINT_TEST", matches = "true")
class DatabaseConstraintsTest {
    @Autowired DataSource dataSource;

    interface CheckedAction { void run(Connection c) throws Exception; }
    void isolated(CheckedAction action) throws Exception {
        try (Connection c = dataSource.getConnection()) {
            assertTrue(java.util.Set.of("kumitate_day2_validation", "kumitate_day2_fresh_validation").contains(c.getCatalog()));
            c.setAutoCommit(false);
            try { action.run(c); } finally { c.rollback(); }
        }
    }
    void run(Connection c, String sql) throws SQLException {
        try (var s = c.createStatement()) { s.executeUpdate(sql); }
    }
    String value(Connection c, String sql) throws SQLException {
        try (var s = c.createStatement(); var r = s.executeQuery(sql)) {
            assertTrue(r.next(), sql); return r.getString(1);
        }
    }
    void rejected(Connection c, int code, String sql) {
        SQLException error = assertThrows(SQLException.class, () -> run(c, sql), sql);
        int actual = error.getErrorCode();
        // MySQL may return the generic FK error when the account has limited privileges.
        boolean expected = actual == code || (code == 1451 && actual == 1217) || (code == 1452 && actual == 1216);
        assertTrue(expected, sql + ": unexpected MySQL error " + actual);
    }

    @Test void primaryUniqueAndNotNull() throws Exception { isolated(c -> {
        rejected(c, 1062, "INSERT INTO users(id,username,name,password_hash) VALUES(1,'pk-test','test','x')");
        rejected(c, 1062, "INSERT INTO projects(id,name,manager_id,start_date,due_date) VALUES(1,'test',1,'2026-01-01','2026-01-01')");
        rejected(c, 1062, "INSERT INTO tasks(id,project_id,name,assignee_id,start_date,due_date) VALUES(1,1,'test',1,'2026-01-01','2026-01-01')");
        rejected(c, 1062, "UPDATE users SET username='admin' WHERE id=2");
        rejected(c, 1062, "UPDATE users SET username='ADMIN' WHERE id=2");
        String[][] columns = {
            {"users", "username", "name", "password_hash", "role", "created_at", "updated_at"},
            {"projects", "name", "manager_id", "start_date", "due_date", "status", "created_at", "updated_at"},
            {"tasks", "project_id", "name", "assignee_id", "start_date", "due_date", "status", "created_at", "updated_at"}
        };
        for (String[] row : columns) for (int i = 1; i < row.length; i++)
            rejected(c, 1048, "UPDATE " + row[0] + " SET " + row[i] + "=NULL WHERE id=1");
        run(c, "INSERT INTO users(id,username,name,password_hash) VALUES(9000,'null-id-test','test','x')");
        run(c, "INSERT INTO projects(id,name,manager_id,start_date,due_date) VALUES(9000,'test',1,'2026-01-01','2026-01-01')");
        run(c, "INSERT INTO tasks(id,project_id,name,assignee_id,start_date,due_date) VALUES(9000,1,'test',1,'2026-01-01','2026-01-01')");
        for (String table : new String[]{"users", "projects", "tasks"})
            rejected(c, 1048, "UPDATE " + table + " SET id=NULL WHERE id=9000");
    }); }

    @Test void allForeignKeysAndRestrictedDeletesAndUpdates() throws Exception { isolated(c -> {
        String[][] keys = {{"users","created_by"},{"users","updated_by"},
            {"projects","manager_id"},{"projects","created_by"},{"projects","updated_by"},
            {"tasks","project_id"},{"tasks","assignee_id"},{"tasks","created_by"},{"tasks","updated_by"}};
        for (String[] key : keys) rejected(c, 1452, "UPDATE " + key[0] + " SET " + key[1] + "=999999 WHERE id=1");
        rejected(c, 1451, "DELETE FROM projects WHERE id=1");
        rejected(c, 1451, "DELETE FROM users WHERE id=1"); // manager
        rejected(c, 1451, "DELETE FROM users WHERE id=2"); // assignee
        rejected(c, 1451, "UPDATE projects SET id=9001 WHERE id=1");
        rejected(c, 1451, "UPDATE users SET id=9001 WHERE id=1");
        rejected(c, 1451, "UPDATE users SET id=9002 WHERE id=2");
        run(c, "INSERT INTO users(id,username,name,password_hash) VALUES(9000,'fk-test','test','x')");
        for (String[] key : new String[][]{{"projects","manager_id"},{"tasks","assignee_id"}}) {
            run(c, "UPDATE " + key[0] + " SET " + key[1] + "=9000 WHERE id=1");
            rejected(c, 1451, "DELETE FROM users WHERE id=9000");
            rejected(c, 1451, "UPDATE users SET id=9001 WHERE id=9000");
            run(c, "UPDATE " + key[0] + " SET " + key[1] + "=1 WHERE id=1");
        }
        run(c, "DELETE FROM tasks WHERE id=5");
        run(c, "DELETE FROM projects WHERE id=2");
        run(c, "DELETE FROM tasks WHERE id=4");
        run(c, "DELETE FROM users WHERE id=3");
    }); }

    @Test void auditReferencesSetNullOnDeleteAndRestrictUpdates() throws Exception { isolated(c -> {
        for (String table : new String[]{"users","projects","tasks"}) for (String column : new String[]{"created_by","updated_by"}) {
            run(c, "INSERT INTO users(id,username,name,password_hash) VALUES(9000,'audit-test','audit','x')");
            run(c, "UPDATE " + table + " SET " + column + "=9000 WHERE id=1");
            rejected(c, 1451, "UPDATE users SET id=9001 WHERE id=9000");
            run(c, "DELETE FROM users WHERE id=9000");
            assertEquals("1", value(c, "SELECT " + column + " IS NULL FROM " + table + " WHERE id=1"));
        }
    }); }

    @Test void everyCheckConstraintAndValidValues() throws Exception { isolated(c -> {
        rejected(c, 3819, "UPDATE users SET role='INVALID' WHERE id=1");
        for (String role : new String[]{"admin","Admin","user","User"})
            rejected(c, 3819, "UPDATE users SET role='" + role + "' WHERE id=1");
        for (String table : new String[]{"projects","tasks"}) {
            rejected(c, 3819, "UPDATE " + table + " SET start_date='2027-01-01',due_date='2026-01-01' WHERE id=1");
            rejected(c, 3819, "UPDATE " + table + " SET status='INVALID' WHERE id=1");
            for (String status : new String[]{"not_started","Not_Started","in_progress","In_Progress","completed","Completed"})
                rejected(c, 3819, "UPDATE " + table + " SET status='" + status + "'," + (table.equals("tasks") ? "completed_at=" + (status.equalsIgnoreCase("completed") ? "'2026-11-24 17:00:00'" : "NULL") + "," : "") + "name=name WHERE id=1");
        }
        rejected(c, 3819, "UPDATE tasks SET priority='INVALID' WHERE id=1");
        for (String priority : new String[]{"high","High","medium","Medium","low","Low"})
            rejected(c, 3819, "UPDATE tasks SET priority='" + priority + "' WHERE id=1");
        rejected(c, 3819, "UPDATE tasks SET status='COMPLETED',completed_at=NULL WHERE id=1");
        rejected(c, 3819, "UPDATE tasks SET status='IN_PROGRESS',completed_at='2026-11-24 17:00:00' WHERE id=1");
        rejected(c, 3819, "UPDATE tasks SET status='NOT_STARTED',completed_at='2026-11-24 17:00:00' WHERE id=1");
        for (String role : new String[]{"ADMIN","USER"}) run(c, "UPDATE users SET role='" + role + "' WHERE id=1");
        for (String status : new String[]{"NOT_STARTED","IN_PROGRESS","COMPLETED"}) {
            run(c, "UPDATE projects SET status='" + status + "' WHERE id=1");
            run(c, "UPDATE tasks SET status='" + status + "',completed_at=" + (status.equals("COMPLETED") ? "'2026-11-24 17:00:00'" : "NULL") + " WHERE id=1");
        }
        for (String priority : new String[]{"HIGH","MEDIUM","LOW"}) run(c, "UPDATE tasks SET priority='" + priority + "' WHERE id=1");
        run(c, "UPDATE tasks SET priority=NULL WHERE id=1");
        for (String table : new String[]{"projects","tasks"}) run(c, "UPDATE " + table + " SET start_date=due_date WHERE id=1");
    }); }

    @Test void defaultsTimestampsAndIndexes() throws Exception { isolated(c -> {
        run(c, "INSERT INTO users(id,username,name,password_hash) VALUES(9000,'default-test','test','x')");
        run(c, "INSERT INTO projects(id,name,manager_id,start_date,due_date) VALUES(9000,'test',9000,'2026-01-01','2026-01-01')");
        run(c, "INSERT INTO tasks(id,project_id,name,assignee_id,start_date,due_date) VALUES(9000,9000,'test',9000,'2026-01-01','2026-01-01')");
        assertEquals("1", value(c, "SELECT role='USER' AND email IS NULL AND created_by IS NULL AND updated_by IS NULL AND created_at IS NOT NULL AND updated_at IS NOT NULL FROM users WHERE id=9000"));
        assertEquals("1", value(c, "SELECT status='NOT_STARTED' AND client_name IS NULL AND description IS NULL AND created_by IS NULL AND updated_by IS NULL AND created_at IS NOT NULL AND updated_at IS NOT NULL FROM projects WHERE id=9000"));
        assertEquals("1", value(c, "SELECT status='NOT_STARTED' AND priority='MEDIUM' AND description IS NULL AND completed_at IS NULL AND created_by IS NULL AND updated_by IS NULL AND created_at IS NOT NULL AND updated_at IS NOT NULL FROM tasks WHERE id=9000"));
        for (String table : new String[]{"users","projects","tasks"}) {
            run(c, "UPDATE " + table + " SET updated_at='2000-01-01 00:00:00' WHERE id=9000");
            run(c, "UPDATE " + table + " SET name='changed' WHERE id=9000");
            assertEquals("1", value(c, "SELECT updated_at > '2000-01-01 00:00:00' FROM " + table + " WHERE id=9000"));
        }
        String indexes = value(c, "SELECT GROUP_CONCAT(CONCAT(table_name,'.',index_name,':',non_unique,':',cols) ORDER BY table_name,index_name SEPARATOR '|') FROM (SELECT table_name,index_name,non_unique,GROUP_CONCAT(column_name ORDER BY seq_in_index) cols FROM information_schema.statistics WHERE table_schema=DATABASE() GROUP BY table_name,index_name,non_unique) i");
        String expected = "projects.PRIMARY:0:id|projects.idx_projects_created_by:1:created_by|projects.idx_projects_due_date:1:due_date|projects.idx_projects_manager_due:1:manager_id,due_date|projects.idx_projects_status_due:1:status,due_date|projects.idx_projects_updated_by:1:updated_by|tasks.PRIMARY:0:id|tasks.idx_tasks_assignee_due:1:assignee_id,due_date|tasks.idx_tasks_created_by:1:created_by|tasks.idx_tasks_due_date:1:due_date|tasks.idx_tasks_project_start:1:project_id,start_date,due_date|tasks.idx_tasks_status_due:1:status,due_date|tasks.idx_tasks_updated_by:1:updated_by|users.PRIMARY:0:id|users.idx_users_created_by:1:created_by|users.idx_users_updated_by:1:updated_by|users.uk_users_username:0:username";
        assertEquals(java.util.Set.of(expected.split("\\|")), java.util.Set.of(indexes.split("\\|")));
    }); }

    @Test void seedValuesAndBcrypt() throws Exception { isolated(c -> {
        assertEquals("3", value(c, "SELECT COUNT(*) FROM users"));
        assertEquals("2", value(c, "SELECT COUNT(*) FROM projects"));
        assertEquals("5", value(c, "SELECT COUNT(*) FROM tasks"));
        assertEquals("山田 太郎", value(c, "SELECT name FROM users WHERE id=1"));
        assertEquals("展示会ブース制作", value(c, "SELECT name FROM projects WHERE id=1"));
        assertEquals("2026-11-23", value(c, "SELECT start_date FROM projects WHERE id=1"));
        assertEquals("2026-11-24 17:00:00", value(c, "SELECT completed_at FROM tasks WHERE id=1"));
        Properties passwords = new Properties();
        String file = c.getCatalog().equals("kumitate_day2_fresh_validation") ? ".env.day2-fresh-credentials" : ".env.dev-credentials";
        try (var reader = Files.newBufferedReader(Path.of(file))) { passwords.load(reader); }
        var encoder = new BCryptPasswordEncoder();
        for (String username : new String[]{"admin","staff01","staff02"}) {
            assertTrue(encoder.matches(passwords.getProperty(username), value(c, "SELECT password_hash FROM users WHERE username='" + username + "'")));
            assertFalse(encoder.matches(passwords.getProperty(username) + "x", value(c, "SELECT password_hash FROM users WHERE username='" + username + "'")));
        }
        if (Files.exists(Path.of(".env.dev-credentials.previous")) && c.getCatalog().equals("kumitate_day2_validation")) {
            Properties old = new Properties();
            try (var reader = Files.newBufferedReader(Path.of(".env.dev-credentials.previous"))) { old.load(reader); }
            for (String username : new String[]{"admin","staff01","staff02"})
                assertFalse(encoder.matches(old.getProperty(username), value(c, "SELECT password_hash FROM users WHERE username='" + username + "'")));
        }
    }); }

    @Test
    @EnabledIfEnvironmentVariable(named = "KUMITATE_COMPARE_SCHEMAS", matches = "true")
    void freshAndExistingSchemasMatch() throws Exception { isolated(c -> {
        for (String table : new String[]{"users", "projects", "tasks"}) {
            String[] definitions = new String[3];
            String[] databases = {"kumitate", "kumitate_day2_validation", "kumitate_day2_fresh_validation"};
            for (int i = 0; i < databases.length; i++) {
                try (var statement = c.createStatement(); var result = statement.executeQuery("SHOW CREATE TABLE " + databases[i] + "." + table)) {
                    assertTrue(result.next());
                    definitions[i] = result.getString(2).replaceAll(" AUTO_INCREMENT=\\d+", "");
                }
            }
            assertEquals(definitions[0], definitions[1], table);
            assertEquals(definitions[0], definitions[2], table);
        }
    }); }
}
