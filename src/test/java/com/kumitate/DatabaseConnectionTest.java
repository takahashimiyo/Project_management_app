package com.kumitate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.assertEquals;

// 明示的に指定したときだけ開発用MySQLに接続する。
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "KUMITATE_DB_TEST", matches = "true")
class DatabaseConnectionTest {
    @Autowired DataSource dataSource;

    @Test
    void connectsToKumitateDatabase() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            assertEquals("kumitate", connection.getCatalog());
        }
    }
}
