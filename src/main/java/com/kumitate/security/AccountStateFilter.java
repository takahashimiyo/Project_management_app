package com.kumitate.security;

import com.kumitate.mapper.UserMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Rechecks committed authentication data before authorization on each request. */
public class AccountStateFilter extends OncePerRequestFilter {
    private final UserMapper users;
    private final AccountRevisions revisions;
    public AccountStateFilter(UserMapper users, AccountRevisions revisions) { this.users = users; this.revisions = revisions; }
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().equals(request.getContextPath() + "/healthz");
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof KumitateUser principal
                && (principal.getRevision() != revisions.current(principal.getId())
                    || !principal.hasSameCredentials(users.findById(principal.getId())))) {
            var session = request.getSession(false);
            if (session != null) session.invalidate();
            SecurityContextHolder.clearContext();
            response.sendRedirect(request.getContextPath() + "/login?expired");
            return;
        }
        chain.doFilter(request, response);
    }
}
