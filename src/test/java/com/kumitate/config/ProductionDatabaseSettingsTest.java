package com.kumitate.config;

import java.sql.Connection;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.nio.file.Path;
import java.nio.file.Files;
import java.security.KeyStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Runs only against the isolated regression DB, using verified TLS and temporary fixtures. */
@EnabledIfEnvironmentVariable(named = "KUMITATE_CONSTRAINT_TEST", matches = "true")
class ProductionDatabaseSettingsTest {
    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");

    private static com.zaxxer.hikari.HikariDataSource dataSource() {
        assertEquals("kumitate_test", System.getenv("MYSQL_DATABASE"));
        assertEquals("kumitate_test_runner", System.getenv("MYSQL_USER"));
        String port = System.getenv("MYSQL_PORT");
        assertNotNull(port);
        return ProductionConfig.createDataSource("jdbc:mysql://localhost:" + port + "/kumitate_test",
                System.getenv("MYSQL_USER"), System.getenv("MYSQL_PASSWORD"));
    }

    private static long assertJapanSession(Connection connection) throws Exception {
        try (var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT @@session.time_zone, TIMESTAMPDIFF(MINUTE, UTC_TIMESTAMP(), NOW()), CONNECTION_ID()")) {
            assertTrue(result.next());
            assertEquals("+09:00", result.getString(1));
            assertEquals(540, result.getInt(2));
            return result.getLong(3);
        }
    }

    @Test void rejectsCertificateForDifferentHostname() {
        try (var source = ProductionConfig.createDataSource("jdbc:mysql://127.0.0.1:" + System.getenv("MYSQL_PORT") + "/kumitate_test",
                System.getenv("MYSQL_USER"), System.getenv("MYSQL_PASSWORD"))) {
            source.setConnectionTimeout(3000);
            Exception failure = assertThrows(Exception.class, source::getConnection);
            assertTrue(causes(failure).contains("subject alternative"), "Expected hostname verification failure");
        }
    }

    @Test void rejectsUntrustedCertificate(@TempDir Path directory) throws Exception {
        Path emptyTrust = directory.resolve("empty.p12");
        KeyStore store = KeyStore.getInstance("PKCS12");
        store.load(null, null);
        try (var output = Files.newOutputStream(emptyTrust)) { store.store(output, "test-only".toCharArray()); }
        try (var source = dataSource()) {
            source.setConnectionTimeout(3000);
            source.addDataSourceProperty("trustCertificateKeyStoreUrl", emptyTrust.toUri().toString());
            source.addDataSourceProperty("trustCertificateKeyStorePassword", "test-only");
            source.addDataSourceProperty("fallbackToSystemTrustStore", "false");
            Exception failure = assertThrows(Exception.class, source::getConnection);
            assertTrue(causes(failure).contains("trustanchors"), "Expected certificate trust failure");
        }
    }

    private static String causes(Throwable error) {
        StringBuilder result = new StringBuilder();
        for (Throwable current = error; current != null; current = current.getCause()) result.append(current.toString().toLowerCase(java.util.Locale.ROOT));
        return result.toString();
    }

    @Test void verifiedTlsUsesJapanTimeForNewAndReconnectedSessions() throws Exception {
        try (var source = dataSource()) {
            source.setMaximumPoolSize(1);
            long first;
            try (var connection = source.getConnection()) {
                first = assertJapanSession(connection);
                try (var statement = connection.createStatement();
                     var result = statement.executeQuery("SHOW SESSION STATUS LIKE 'Ssl_cipher'")) {
                    assertTrue(result.next());
                    assertFalse(result.getString(2).isBlank());
                }
            }
            source.getHikariPoolMXBean().softEvictConnections();
            try (var connection = source.getConnection()) {
                assertNotEquals(first, assertJapanSession(connection));
            }
        }
    }

    @Test void timestampsAndDateColumnsMatchJapanTime() throws Exception {
        try (var source = dataSource(); var connection = source.getConnection()) {
            assertJapanSession(connection);
            connection.setAutoCommit(false);
            try {
                long project;
                try (var statement = connection.prepareStatement("INSERT INTO projects(name,manager_id,start_date,due_date) VALUES ('timezone test',1,'2026-01-01','2026-01-02')", Statement.RETURN_GENERATED_KEYS)) {
                    assertEquals(1, statement.executeUpdate());
                    try (var keys = statement.getGeneratedKeys()) { assertTrue(keys.next()); project = keys.getLong(1); }
                }
                try (var statement = connection.prepareStatement("UPDATE projects SET name='timezone test updated', updated_at=CURRENT_TIMESTAMP WHERE id=?")) {
                    statement.setLong(1, project); assertEquals(1, statement.executeUpdate());
                }
                long task;
                try (var statement = connection.prepareStatement("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status) VALUES (?,'timezone task',1,'2026-01-01','2026-01-02','NOT_STARTED')", Statement.RETURN_GENERATED_KEYS)) {
                    statement.setLong(1, project); assertEquals(1, statement.executeUpdate());
                    try (var keys = statement.getGeneratedKeys()) { assertTrue(keys.next()); task = keys.getLong(1); }
                }
                try (var statement = connection.prepareStatement("UPDATE tasks SET status='COMPLETED',completed_at=CURRENT_TIMESTAMP WHERE id=?")) {
                    statement.setLong(1, task); assertEquals(1, statement.executeUpdate());
                }
                try (var statement = connection.prepareStatement("SELECT p.created_at,p.updated_at,t.completed_at,p.start_date,p.due_date FROM projects p JOIN tasks t ON t.project_id=p.id WHERE p.id=? AND t.id=?")) {
                    statement.setLong(1, project); statement.setLong(2, task);
                    try (var result = statement.executeQuery()) {
                        assertTrue(result.next());
                        for (int i = 1; i <= 3; i++) {
                            LocalDateTime actual = result.getObject(i, LocalDateTime.class);
                            assertTrue(Math.abs(Duration.between(actual, LocalDateTime.now(TOKYO)).getSeconds()) < 60);
                        }
                        assertEquals(LocalDate.of(2026, 1, 1), result.getObject(4, LocalDate.class));
                        assertEquals(LocalDate.of(2026, 1, 2), result.getObject(5, LocalDate.class));
                    }
                }
            } finally { connection.rollback(); }
        }
    }
}
