package com.kumitate.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.web.filter.OncePerRequestFilter;

/** Validate before the authentication filter; never retain the password. */
public class LoginValidationFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!"POST".equals(request.getMethod()) || !request.getRequestURI().equals(request.getContextPath() + "/login")) {
            chain.doFilter(request, response); return;
        }
        String username = request.getParameter("username");
        username = username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
        String password = request.getParameter("password");
        boolean badUsername = !username.matches("[a-z0-9_-]{1,50}");
        boolean badPassword = password == null || password.isEmpty() || password.getBytes(StandardCharsets.UTF_8).length > 72;
        if (badUsername || badPassword) {
            request.setAttribute("username", username.length() <= 50 ? username : "");
            if (badUsername) request.setAttribute("usernameError", "ユーザーIDは半角英数字・ハイフン・アンダースコアの1〜50文字で入力してください。");
            if (badPassword) request.setAttribute("passwordError", "パスワードは1〜72バイトで入力してください。");
            request.getRequestDispatcher("/login").forward(request, response);
            return;
        }
        final String normalized = username;
        chain.doFilter(new HttpServletRequestWrapper(request) {
            @Override public String getParameter(String name) {
                return "username".equals(name) ? normalized : super.getParameter(name);
            }
        }, response);
    }
}
