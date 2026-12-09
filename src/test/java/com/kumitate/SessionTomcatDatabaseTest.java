package com.kumitate;

import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "KUMITATE_CONSTRAINT_TEST", matches = "true")
class SessionTomcatDatabaseTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    private static String csrf(String html) {
        var match = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"").matcher(html);
        assertTrue(match.find(), "CSRF token missing");
        return match.group(1);
    }

    private static String sessionCookie(HttpResponse<?> response) {
        return response.headers().allValues("set-cookie").stream()
                .flatMap(header -> HttpCookie.parse(header).stream())
                .filter(cookie -> cookie.getName().equalsIgnoreCase("JSESSIONID"))
                .map(HttpCookie::getValue).findFirst().orElseThrow();
    }

    @Test void loginRotatesSessionAndLogoutInvalidatesItOnRealTomcat() throws Exception {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        assertEquals("kumitate_test_runner@%", jdbc.queryForObject("SELECT CURRENT_USER()", String.class));
        String username = "session" + UUID.randomUUID().toString().replace("-", "");
        String password = UUID.randomUUID().toString();
        Long id = null;
        try {
            jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES (?,?,?,'USER')",
                    username, "セッション検証", encoder.encode(password));
            id = jdbc.queryForObject("SELECT id FROM users WHERE username=?", Long.class, username);
            var http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                    .connectTimeout(Duration.ofSeconds(5)).build();
            String base = "http://127.0.0.1:" + port;
            var loginPage = http.send(HttpRequest.newBuilder(URI.create(base + "/login")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, loginPage.statusCode());
            String before = sessionCookie(loginPage);
            assertFalse(before.isBlank());
            var anonymous = http.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .header("Cookie", "JSESSIONID=" + before).GET().build(), HttpResponse.BodyHandlers.discarding());
            assertEquals(302, anonymous.statusCode());
            assertTrue(anonymous.headers().firstValue("location").orElse("").contains("/login"));
            String form = "username=" + URLEncoder.encode(username, StandardCharsets.UTF_8)
                    + "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8)
                    + "&_csrf=" + URLEncoder.encode(csrf(loginPage.body()), StandardCharsets.UTF_8);
            var login = http.send(HttpRequest.newBuilder(URI.create(base + "/login"))
                    .header("Cookie", "JSESSIONID=" + before)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.discarding());
            assertEquals(302, login.statusCode());
            assertEquals("/dashboard", URI.create(login.headers().firstValue("location").orElseThrow()).getPath());
            String after = sessionCookie(login);
            assertFalse(after.isBlank());
            assertFalse(before.equals(after), "Session ID was not rotated");
            var dashboard = http.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .header("Cookie", "JSESSIONID=" + after).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, dashboard.statusCode());
            var oldSession = http.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .header("Cookie", "JSESSIONID=" + before).GET().build(), HttpResponse.BodyHandlers.discarding());
            assertEquals(302, oldSession.statusCode());
            assertTrue(oldSession.headers().firstValue("location").orElse("").contains("/login"));
            var logout = http.send(HttpRequest.newBuilder(URI.create(base + "/logout"))
                    .header("Cookie", "JSESSIONID=" + after)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("_csrf="
                            + URLEncoder.encode(csrf(dashboard.body()), StandardCharsets.UTF_8))).build(),
                    HttpResponse.BodyHandlers.discarding());
            assertEquals(302, logout.statusCode());
            assertTrue(logout.headers().firstValue("location").orElse("").contains("/login?logout"));
            var invalidated = http.send(HttpRequest.newBuilder(URI.create(base + "/dashboard"))
                    .header("Cookie", "JSESSIONID=" + after).GET().build(), HttpResponse.BodyHandlers.discarding());
            assertEquals(302, invalidated.statusCode());
            assertTrue(invalidated.headers().firstValue("location").orElse("").contains("/login"));
        } finally {
            if (id != null) jdbc.update("DELETE FROM users WHERE id=? AND username=?", id, username);
        }
    }
}
