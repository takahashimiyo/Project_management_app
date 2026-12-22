package com.kumitate.config;

import com.kumitate.security.LoginValidationFilter;
import com.kumitate.security.AccountStateFilter;
import com.kumitate.security.AccountRevisions;
import com.kumitate.mapper.UserMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.beans.factory.ObjectProvider;
import com.kumitate.security.ProductionBasicFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, UserMapper users, AccountRevisions revisions, ObjectProvider<ProductionBasicFilter> basicFilter) throws Exception {
        ProductionBasicFilter filter = basicFilter.getIfAvailable();
        if (filter != null) http.addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class);
        return http.authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.FORWARD, jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers("/healthz", "/login", "/css/**", "/images/**", "/js/**").permitAll()
                .requestMatchers("/users", "/users/**").hasRole("ADMIN")
                .requestMatchers("/tasks/*/delete").hasRole("ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/projects", "/projects/**").hasRole("ADMIN")
                .requestMatchers("/projects/new", "/projects/*/edit", "/projects/*/delete").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/dashboard", true).failureHandler((request, response, exception) -> {
                if (exception instanceof org.springframework.security.authentication.AuthenticationServiceException) response.sendError(500);
                else {
                    request.getSession().setAttribute("loginUsername", request.getParameter("username"));
                    response.sendRedirect(request.getContextPath() + "/login?error");
                }
            }).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout").invalidateHttpSession(true).deleteCookies("JSESSIONID"))
            .sessionManagement(session -> session.sessionFixation(fixation -> fixation.changeSessionId()))
            .addFilterBefore(new LoginValidationFilter(), UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new AccountStateFilter(users, revisions), org.springframework.security.web.access.intercept.AuthorizationFilter.class)
            .build();
    }
}
