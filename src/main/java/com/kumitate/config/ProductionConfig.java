package com.kumitate.config;

import com.kumitate.security.ProductionBasicFilter;
import com.zaxxer.hikari.HikariDataSource;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

@Configuration
@Profile("prod")
public class ProductionConfig {
    private static final Pattern JDBC_URL = Pattern.compile(
            "\\Ajdbc:mysql://([A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*)(?::([0-9]{1,5}))?/([A-Za-z0-9_]+)\\z");

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing required environment variable: " + name);
        return value;
    }

    @Bean
    DataSource productionDataSource() {
        String url = required("SPRING_DATASOURCE_URL");
        String username = required("SPRING_DATASOURCE_USERNAME");
        String password = required("SPRING_DATASOURCE_PASSWORD");
        return createDataSource(url, username, password);
    }

    static HikariDataSource createDataSource(String url, String username, String password) {
        HikariDataSource source = new HikariDataSource();
        source.setJdbcUrl(verifiedJdbcUrl(url));
        source.setUsername(username);
        source.setPassword(password);
        source.setMaximumPoolSize(5);
        source.addDataSourceProperty("connectionTimeZone", "+09:00");
        source.addDataSourceProperty("forceConnectionTimeZoneToSession", "true");
        return source;
    }

    static String verifiedJdbcUrl(String url) {
        var match = JDBC_URL.matcher(url);
        if (!match.matches() || match.group(1).length() > 253
                || (match.group(2) != null && (Integer.parseInt(match.group(2)) < 1 || Integer.parseInt(match.group(2)) > 65535))) {
            throw new IllegalStateException("SPRING_DATASOURCE_URL must contain only a MySQL hostname, optional port and database name");
        }
        return url + "?sslMode=VERIFY_IDENTITY";
    }

    @Bean
    ProductionBasicFilter productionBasicFilter() {
        return new ProductionBasicFilter(required("APP_AUTH_USERNAME"), required("APP_AUTH_PASSWORD"));
    }

    @Bean
    FilterRegistrationBean<ProductionBasicFilter> disableContainerRegistration(ProductionBasicFilter filter) {
        FilterRegistrationBean<ProductionBasicFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
