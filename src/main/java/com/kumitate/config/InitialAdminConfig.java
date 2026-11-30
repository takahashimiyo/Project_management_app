package com.kumitate.config;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Configuration
public class InitialAdminConfig {
    @Bean
    @ConditionalOnProperty(name = "kumitate.initial-admin.enabled", havingValue = "true")
    ApplicationRunner createInitialAdmin(JdbcTemplate jdbc, TransactionTemplate transactions, PasswordEncoder encoder, Environment env) {
        return args -> transactions.executeWithoutResult(status -> {
            Integer lock = jdbc.queryForObject("SELECT GET_LOCK('kumitate_initial_admin', 10)", Integer.class);
            if (lock == null || lock != 1) throw new IllegalStateException("Initial administrator lock unavailable");
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int result) {
                    jdbc.queryForObject("SELECT RELEASE_LOCK('kumitate_initial_admin')", Integer.class);
                }
            });
            {
                Long count = jdbc.queryForObject("SELECT (SELECT COUNT(*) FROM users) + (SELECT COUNT(*) FROM projects) + (SELECT COUNT(*) FROM tasks)", Long.class);
                if (count == null || count != 0) throw new IllegalStateException("Initial administrator requires an empty database");
                String username = env.getProperty("KUMITATE_INITIAL_ADMIN_USERNAME", "").strip().toLowerCase(Locale.ROOT);
                String name = env.getProperty("KUMITATE_INITIAL_ADMIN_NAME", "").strip();
                String password = env.getProperty("KUMITATE_INITIAL_ADMIN_PASSWORD", "");
                if (!username.matches("[a-z0-9_-]{1,50}") || name.isEmpty() || name.length() > 50
                        || !validPassword(password)) {
                    throw new IllegalStateException("Invalid initial administrator settings");
                }
                jdbc.update("INSERT INTO users (username, name, password_hash, role) VALUES (?, ?, ?, 'ADMIN')", username, name, encoder.encode(password));
            }
        });
    }

    static boolean validPassword(String password) {
        return password.codePointCount(0, password.length()) >= 8
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
