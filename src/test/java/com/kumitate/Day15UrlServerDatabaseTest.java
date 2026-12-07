package com.kumitate;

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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

/** Exercises the actual servlet query decoding and MySQL lookup, not MockMvc's URI parsing. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named="KUMITATE_CONSTRAINT_TEST", matches="true")
class Day15UrlServerDatabaseTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    @Test void browserEncodedQueryRoundTripsThroughServerDatabaseAndSelectedOption() throws Exception {
        assertEquals("kumitate_test", jdbc.queryForObject("SELECT DATABASE()", String.class));
        assertEquals("kumitate_test_runner@%", jdbc.queryForObject("SELECT CURRENT_USER()", String.class));
        String suffix=UUID.randomUUID().toString().replace("-", "");
        String username="d15url"+suffix, password=UUID.randomUUID().toString();
        String prefix="URL検証"+suffix;
        String client=prefix+" 日本 &+%😀", name="url-test-"+suffix;
        Long id=null;
        try {
            jdbc.update("INSERT INTO users(username,name,password_hash,role) VALUES (?,?,?,'USER')",username,"URL検証",encoder.encode(password));
            id=jdbc.queryForObject("SELECT id FROM users WHERE username=?",Long.class,username);
            jdbc.update("INSERT INTO projects(name,client_name,manager_id,start_date,due_date,status) VALUES (?,?,?,'2099-01-01','2100-01-01','IN_PROGRESS')",name,client,id);
            jdbc.update("INSERT INTO projects(name,client_name,manager_id,start_date,due_date,status) VALUES (?,?,?,'2099-01-01','2100-01-02','IN_PROGRESS')",name+"-different",prefix+" 日本 & %😀",id);
            var http=HttpClient.newBuilder().cookieHandler(new CookieManager()).followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(5)).build();
            String base="http://127.0.0.1:"+port;
            var loginPage=http.send(HttpRequest.newBuilder(URI.create(base+"/login")).GET().build(),HttpResponse.BodyHandlers.ofString());
            var csrf=Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"").matcher(loginPage.body());
            assertTrue(csrf.find());
            String form="username="+username+"&password="+URLEncoder.encode(password,StandardCharsets.UTF_8)+"&_csrf="+URLEncoder.encode(csrf.group(1),StandardCharsets.UTF_8);
            var login=http.send(HttpRequest.newBuilder(URI.create(base+"/login")).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form)).build(),HttpResponse.BodyHandlers.discarding());
            assertEquals(302,login.statusCode());
            assertEquals("/dashboard",URI.create(login.headers().firstValue("location").orElseThrow()).getPath());
            String encoded=URLEncoder.encode(client,StandardCharsets.UTF_8);
            assertTrue(encoded.contains("+")); assertTrue(encoded.contains("%2B")); assertTrue(encoded.contains("%26")); assertTrue(encoded.contains("%25"));
            var response=http.send(HttpRequest.newBuilder(URI.create(base+"/projects?client="+encoded)).GET().build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(200,response.statusCode());
            assertTrue(response.body().contains(name));
            assertFalse(response.body().contains(name+"-different"));
            assertTrue(response.body().contains("value=\""+prefix+" 日本 &amp;+%😀\" selected=\"selected\""));
        } finally {
            if (id != null) {
                jdbc.update("DELETE FROM projects WHERE manager_id=? AND name IN (?,?)",id,name,name+"-different");
                jdbc.update("DELETE FROM users WHERE id=? AND username=?",id,username);
            }
        }
    }
}
