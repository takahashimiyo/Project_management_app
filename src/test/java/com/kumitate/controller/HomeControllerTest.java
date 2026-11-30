package com.kumitate.controller;

import com.kumitate.config.SecurityConfig;
import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@WebMvcTest(HomeController.class)
@Import(SecurityConfig.class)
class HomeControllerTest {
    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @MockitoBean UserDetailsService users;

    @Test void loginAndProtectedResources() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
        mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/css/login.css")).andExpect(status().isOk());
        mvc.perform(post("/login")).andExpect(status().isForbidden());
        mvc.perform(post("/login").with(csrf().useInvalidToken())).andExpect(status().isForbidden());
        mvc.perform(post("/login").with(csrf()).param("username", "").param("password", ""))
            .andExpect(forwardedUrl("/login")).andExpect(request().attribute("usernameError", org.hamcrest.Matchers.notNullValue())).andExpect(request().attribute("passwordError", org.hamcrest.Matchers.notNullValue()));
    }
    @Test void loginNormalizesIdAndLogoutInvalidatesSession() throws Exception {
        String password = UUID.randomUUID().toString();
        User record = new User(); record.setUsername("member"); record.setName("<名前>"); record.setRole("ADMIN"); record.setPasswordHash(encoder.encode(password));
        when(users.loadUserByUsername("member")).thenReturn(new KumitateUser(record));
        MockHttpSession original = new MockHttpSession(); String previous = original.getId();
        var result = mvc.perform(post("/login").session(original).with(csrf()).param("username", " MEMBER ").param("password", password))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/dashboard")).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotEquals(previous, session.getId());
        mvc.perform(get("/dashboard").session(session)).andExpect(status().isOk()).andExpect(model().attribute("displayName", "<名前>")).andExpect(model().attribute("roleLabel", "管理者"));
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        assertTrue(session.isInvalid());
    }
    @Test void wrongCredentialsUseSameFailure() throws Exception {
        String password = UUID.randomUUID().toString();
        User record = new User(); record.setUsername("member"); record.setName("名前"); record.setRole("USER"); record.setPasswordHash(encoder.encode(password));
        when(users.loadUserByUsername("missing")).thenThrow(new UsernameNotFoundException("not found"));
        when(users.loadUserByUsername("member")).thenReturn(new KumitateUser(record));
        mvc.perform(post("/login").with(csrf()).param("username", "missing").param("password", password)).andExpect(redirectedUrl("/login?error"));
        mvc.perform(post("/login").with(csrf()).param("username", "member").param("password", password + "x")).andExpect(redirectedUrl("/login?error"));
    }
}
