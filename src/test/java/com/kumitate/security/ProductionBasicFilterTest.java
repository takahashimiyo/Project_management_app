package com.kumitate.security;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.junit.jupiter.api.Assertions.*;

class ProductionBasicFilterTest {
    private final ProductionBasicFilter filter = new ProductionBasicFilter("test-user", "test-pass");

    @Test void blocksMissingOrInvalidCredentials() throws Exception {
        for (String header : new String[] {"", "Basic !!!", "Basic " + encode("wrong:credentials")}) {
            var request = new MockHttpServletRequest("GET", "/login");
            request.addHeader("Authorization", header);
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());
            assertEquals(401, response.getStatus());
            assertTrue(response.getHeader("WWW-Authenticate").startsWith("Basic "));
        }
    }

    @Test void allowsValidCredentialsAndHealthWithoutCredentials() throws Exception {
        var login = new MockHttpServletRequest("POST", "/login");
        login.addHeader("Authorization", "Basic " + encode("test-user:test-pass"));
        var loginChain = new MockFilterChain();
        filter.doFilter(login, new MockHttpServletResponse(), loginChain);
        assertNotNull(loginChain.getRequest());
        var healthChain = new MockFilterChain();
        filter.doFilter(new MockHttpServletRequest("GET", "/healthz"), new MockHttpServletResponse(), healthChain);
        assertNotNull(healthChain.getRequest());
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
