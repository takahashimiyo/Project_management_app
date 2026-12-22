package com.kumitate.config;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "KUMITATE_CONSTRAINT_TEST", matches = "true")
class SchemaCollationDatabaseTest {
    @Autowired DataSource dataSource;

    @Test void everyTableAndStringColumnUsesLocalCollation() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertEquals("kumitate_test", connection.getCatalog());
            try (var statement = connection.createStatement(); var result = statement.executeQuery(
                    "SELECT COUNT(*), SUM(TABLE_COLLATION='utf8mb4_0900_ai_ci') FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('users','projects','tasks')")) {
                assertTrue(result.next()); assertEquals(3, result.getInt(1)); assertEquals(3, result.getInt(2));
            }
            try (var statement = connection.createStatement(); var result = statement.executeQuery(
                    "SELECT COUNT(*), SUM(COLLATION_NAME='utf8mb4_0900_ai_ci') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('users','projects','tasks') AND COLLATION_NAME IS NOT NULL")) {
                assertTrue(result.next()); assertEquals(13, result.getInt(1)); assertEquals(13, result.getInt(2));
            }
        }
    }
}
