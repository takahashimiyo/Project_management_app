package com.kumitate.config;

import com.mysql.cj.conf.ConnectionUrl;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProductionJdbcUrlTest {
    @Test void acceptsTypicalHostDatabaseAndOptionalPort() {
        for (String url : new String[] {
                "jdbc:mysql://sample.cluster.tidbcloud.com:4000/test",
                "jdbc:mysql://sample.cluster.tidbcloud.com/test_db",
                "jdbc:mysql://localhost:3306/test"}) {
            assertEquals(url + "?sslMode=VERIFY_IDENTITY", ProductionConfig.verifiedJdbcUrl(url));
        }
    }

    @Test void rejectsParametersCredentialsAndAlternateHostForms() {
        for (String url : new String[] {
                "jdbc:mysql://sample.example/test?sslMode=DISABLED",
                "jdbc:mysql://user:password@sample.example/test",
                "jdbc:mysql://address=(host=sample.example)(sslMode=DISABLED)/test",
                "jdbc:mysql://(host=sample.example)(sslMode=DISABLED)/test",
                "jdbc:mysql://sample.example,other.example/test",
                "jdbc:mysql://sample.example/test#fragment",
                "jdbc:mysql://sample.example/test%3FsslMode%3DDISABLED"}) {
            assertThrows(IllegalStateException.class, () -> ProductionConfig.verifiedJdbcUrl(url));
        }
    }

    @Test void rejectsMalformedUrlsAndPorts() {
        for (String url : new String[] {
                "", "jdbc:mysql://sample.example", "jdbc:mysql://sample.example/", "jdbc:mysql://sample.example:0/test",
                "jdbc:mysql://sample.example:65536/test", "jdbc:mysql://-sample.example/test",
                "jdbc:mysql://sample..example/test", "jdbc:mysql://sample.example/test/extra",
                "jdbc:mysql://sample.example/test\n", "jdbc:mysql://sample.example/test name"}) {
            assertThrows(IllegalStateException.class, () -> ProductionConfig.verifiedJdbcUrl(url));
        }
    }

    @Test void connectorUsesIdentityVerificationForAcceptedUrls() {
        for (String url : new String[] {"jdbc:mysql://sample.cluster.tidbcloud.com:4000/test", "jdbc:mysql://localhost/test_db"}) {
            var driverUrl = ConnectionUrl.getConnectionUrlInstance(ProductionConfig.verifiedJdbcUrl(url), new Properties());
            assertEquals("VERIFY_IDENTITY", driverUrl.getMainHost().getProperty("sslMode"));
        }
    }

    @Test void productionConnectionPropertiesPreserveTlsAndSetJapanTime() {
        try (var source = ProductionConfig.createDataSource("jdbc:mysql://localhost/test", "test", "test")) {
            var properties = source.getDataSourceProperties();
            assertEquals("+09:00", properties.getProperty("connectionTimeZone"));
            assertEquals("true", properties.getProperty("forceConnectionTimeZoneToSession"));
            var driverUrl = ConnectionUrl.getConnectionUrlInstance(source.getJdbcUrl(), properties);
            assertEquals("VERIFY_IDENTITY", driverUrl.getMainHost().getProperty("sslMode"));
            assertEquals("+09:00", driverUrl.getMainHost().getProperty("connectionTimeZone"));
            assertEquals("true", driverUrl.getMainHost().getProperty("forceConnectionTimeZoneToSession"));
        }
    }
}
