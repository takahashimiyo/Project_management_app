package com.kumitate;

import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Pattern;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(SessionExpirationTest.SessionEndpoint.class)
class SessionExpirationTest {
    @LocalServerPort int port;
    @Autowired PasswordEncoder encoder;
    @MockitoBean UserMapper mapper;

    @TestConfiguration
    @RestController
    static class SessionEndpoint {
        @GetMapping("/test/session-expiration")
        String shorten(HttpSession session) {
            int configured = session.getMaxInactiveInterval();
            session.setMaxInactiveInterval(2);
            return Integer.toString(configured);
        }
    }

    @Test
    void timeoutExpiresRealServerSession() throws Exception {
        String password = UUID.randomUUID().toString();
        User user = new User();
        user.setId(1L); user.setUsername("sessiontest"); user.setName("Test"); user.setRole("USER"); user.setPasswordHash(encoder.encode(password));
        when(mapper.findByUsername("sessiontest")).thenReturn(user);
        when(mapper.findById(1L)).thenReturn(user);
        var cookies = new CookieManager();
        var client = HttpClient.newBuilder().cookieHandler(cookies).followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(5)).build();
        String base = "http://127.0.0.1:" + port;
        var loginPage = client.send(HttpRequest.newBuilder(URI.create(base + "/login")).GET().build(), HttpResponse.BodyHandlers.ofString());
        var matcher = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"").matcher(loginPage.body());
        assertTrue(matcher.find());
        String form = "username=sessiontest&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8) + "&_csrf=" + URLEncoder.encode(matcher.group(1), StandardCharsets.UTF_8);
        var login = client.send(HttpRequest.newBuilder(URI.create(base + "/login")).header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.discarding());
        assertEquals(302, login.statusCode());
        assertEquals("/dashboard", URI.create(login.headers().firstValue("location").orElseThrow()).getPath());
        var interval = client.send(HttpRequest.newBuilder(URI.create(base + "/test/session-expiration")).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, interval.statusCode());
        assertEquals("1800", interval.body());
        Thread.sleep(3500);
        var expired = client.send(HttpRequest.newBuilder(URI.create(base + "/dashboard")).GET().build(), HttpResponse.BodyHandlers.discarding());
        assertEquals(302, expired.statusCode());
        assertEquals("/login", URI.create(expired.headers().firstValue("location").orElseThrow()).getPath());
    }
}
