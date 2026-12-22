package com.kumitate.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import org.springframework.web.filter.OncePerRequestFilter;

public class ProductionBasicFilter extends OncePerRequestFilter {
    private final byte[] expected;

    public ProductionBasicFilter(String username, String password) {
        if (username.contains(":")) throw new IllegalStateException("APP_AUTH_USERNAME must not contain a colon");
        expected = (username + ":" + password).getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().equals(request.getContextPath() + "/healthz");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        byte[] supplied = new byte[0];
        try {
            if (header != null && header.regionMatches(true, 0, "Basic ", 0, 6))
                supplied = Base64.getDecoder().decode(header.substring(6));
        } catch (IllegalArgumentException ignored) {
            // Invalid credentials receive the same response as missing credentials.
        }
        if (MessageDigest.isEqual(expected, supplied)) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader("WWW-Authenticate", "Basic realm=\"Kumitate\", charset=\"UTF-8\"");
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
    }
}
