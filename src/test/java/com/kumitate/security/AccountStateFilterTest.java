package com.kumitate.security;

import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountStateFilterTest {
    private User user(String username, String role, String hash) {
        User u = new User(); u.setId(42L); u.setUsername(username); u.setName("name"); u.setRole(role); u.setPasswordHash(hash); return u;
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    private boolean request(KumitateUser principal, User current) throws Exception {
        UserMapper mapper = mock(UserMapper.class); when(mapper.findById(42L)).thenReturn(current);
        var request = new MockHttpServletRequest(); var session = new MockHttpSession(); request.setSession(session);
        var response = new MockHttpServletResponse(); var chain = new MockFilterChain();
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
        new AccountStateFilter(mapper, new AccountRevisions()).doFilter(request, response, chain);
        if (session.isInvalid()) { assertEquals("/login?expired", response.getRedirectedUrl()); assertNull(chain.getRequest()); }
        else assertNotNull(chain.getRequest());
        return session.isInvalid();
    }
    @Test void checksOnlyAuthenticationDataForEverySession() throws Exception {
        var principal = new KumitateUser(user("member", "ADMIN", "hash"));
        User changedName = user("member", "ADMIN", "hash"); changedName.setName("changed"); changedName.setEmail("changed@example.org");
        assertFalse(request(principal, changedName));
        assertTrue(request(principal, null));
        assertTrue(request(principal, user("renamed", "ADMIN", "hash")));
        assertTrue(request(principal, user("member", "USER", "hash")));
        assertTrue(request(principal, user("member", "ADMIN", "new-hash")));
        assertTrue(request(principal, user("member", "ADMIN", "new-hash")));
        assertFalse(request(new KumitateUser(user("member", "ADMIN", "new-hash")), user("member", "ADMIN", "new-hash")));
    }
    @Test void commitRevokesEveryOldSessionEvenIfValuesReturnToOriginal() throws Exception {
        var revisions = new AccountRevisions(); var original = user("member", "ADMIN", "hash");
        var first = new KumitateUser(original, revisions.current(42L));
        var second = new KumitateUser(original, revisions.current(42L));
        UserMapper mapper = mock(UserMapper.class); when(mapper.findById(42L)).thenReturn(original);
        org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
        try {
            revisions.revokeAfterCommit(42L);
            for (var sync : org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations()) sync.afterCommit();
        } finally { org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization(); }
        for (var principal : new KumitateUser[]{first, second}) {
            var request = new MockHttpServletRequest(); var session = new MockHttpSession(); request.setSession(session);
            SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
            new AccountStateFilter(mapper, revisions).doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
            assertTrue(session.isInvalid());
        }
        assertEquals(0, revisions.current(43L));
    }
}
