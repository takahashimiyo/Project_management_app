package com.kumitate.controller;

import com.kumitate.config.SecurityConfig;
import com.kumitate.model.User;
import com.kumitate.mapper.UserMapper;
import com.kumitate.security.KumitateUser;
import com.kumitate.service.UserManagementService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@WebMvcTest(UserController.class) @Import(SecurityConfig.class)
class UserControllerTest {
 @Autowired MockMvc mvc; @MockitoBean UserManagementService service; @MockitoBean UserDetailsService details;
 @MockitoBean UserMapper mapper;
 @MockitoBean com.kumitate.security.AccountRevisions revisions;
 KumitateUser principal(String role){User u=new User();u.setId(1L);u.setUsername("admin");u.setName("管理者");u.setRole(role);u.setPasswordHash("hidden-hash");when(mapper.findById(1L)).thenReturn(u);return new KumitateUser(u);}
 User record(){User u=new User();u.setId(2L);u.setUsername("staff");u.setName("<name>");u.setRole("USER");u.setPasswordHash("hidden-hash");return u;}
 @Test void accessAndRendering() throws Exception {
  when(service.all()).thenReturn(List.of(record()));when(service.get(2L)).thenReturn(record());
  mvc.perform(get("/users")).andExpect(redirectedUrl("/login"));
  mvc.perform(get("/users").with(user(principal("USER")))).andExpect(status().isForbidden());
  mvc.perform(post("/users").with(user(principal("USER"))).with(csrf())).andExpect(status().isForbidden());
  mvc.perform(post("/users").with(user(principal("ADMIN")))).andExpect(status().isForbidden());
  mvc.perform(post("/users/2/delete").with(user(principal("USER"))).with(csrf())).andExpect(status().isForbidden());
  mvc.perform(post("/users/2/delete").with(user(principal("ADMIN")))).andExpect(status().isForbidden());
  mvc.perform(get("/users").with(user(principal("ADMIN")))).andExpect(status().isOk()).andExpect(content().string(containsString("&lt;name&gt;"))).andExpect(content().string(not(containsString("hidden-hash"))));
  mvc.perform(get("/users/2").with(user(principal("ADMIN")))).andExpect(status().isOk()).andExpect(content().string(not(containsString("hidden-hash"))));
  mvc.perform(get("/users/2/edit").with(user(principal("ADMIN")))).andExpect(status().isOk()).andExpect(content().string(not(containsString("hidden-hash"))));
 }
 @Test void registrationValidatesAndNormalizes() throws Exception {
  when(service.create(any(),eq(1L))).thenReturn(2L);
  mvc.perform(post("/users").with(user(principal("ADMIN"))).with(csrf()).param("username"," STAFF ").param("name","名前").param("role","USER").param("password","password123").param("passwordConfirmation","password123"))
    .andExpect(redirectedUrl("/users/2"));
  verify(service).create(argThat(f->f.getUsername().equals("staff")),eq(1L));
  mvc.perform(post("/users").with(user(principal("ADMIN"))).with(csrf()).param("username","bad!").param("name","").param("role","OTHER").param("password","short").param("passwordConfirmation","different"))
    .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("userForm","username","name","role","password","passwordConfirmation"));
  when(service.duplicate("staff",null)).thenReturn(true);
  mvc.perform(post("/users").with(user(principal("ADMIN"))).with(csrf()).param("username","STAFF").param("name","名前").param("role","USER").param("password","password123").param("passwordConfirmation","password123"))
    .andExpect(model().attributeHasFieldErrors("userForm","username"));
 }
 @Test void updateAndDeletion() throws Exception {
  when(service.get(2L)).thenReturn(record());
  mvc.perform(post("/users/2/update").with(user(principal("ADMIN"))).with(csrf()).param("username","staff").param("name","新しい名前").param("role","USER")) .andExpect(redirectedUrl("/users/2"));
  mvc.perform(post("/users/2/delete").with(user(principal("ADMIN"))).with(csrf())).andExpect(redirectedUrl("/users"));
  doThrow(new UserManagementService.RuleException("削除できません")).when(service).delete(2L,1L);
  mvc.perform(post("/users/2/delete").with(user(principal("ADMIN"))).with(csrf())).andExpect(redirectedUrl("/users/2")).andExpect(flash().attribute("error","削除できません"));
  when(service.get(999L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
  mvc.perform(get("/users/999").with(user(principal("ADMIN")))).andExpect(status().isNotFound());
 }
 @Test void rejectsByteLimitAndInvalidEmail() throws Exception {
  mvc.perform(post("/users").with(user(principal("ADMIN"))).with(csrf()).param("username","staff").param("name","名前").param("email","invalid-address").param("role","USER").param("password","あ".repeat(25)).param("passwordConfirmation","あ".repeat(25)))
   .andExpect(model().attributeHasFieldErrors("userForm","email","password"));
 }
 @Test void selfDeleteIsDisabledAndOtherDeleteIdentifiesEscapedTarget() throws Exception {
  User self=record();self.setId(1L);self.setUsername("renamed-admin");when(service.get(1L)).thenReturn(self);
  mvc.perform(get("/users/1").with(user(principal("ADMIN"))))
   .andExpect(status().isOk()).andExpect(content().string(containsString("ログイン中のユーザーは削除できません。")))
   .andExpect(content().string(containsString("disabled"))).andExpect(content().string(not(containsString("id=\"delete-confirm\""))))
   .andExpect(content().string(not(containsString("/users/1/delete"))));
  User other=record();other.setUsername("<script>alert(1)</script>");when(service.get(2L)).thenReturn(other);
  mvc.perform(get("/users/2").with(user(principal("ADMIN"))))
   .andExpect(status().isOk()).andExpect(content().string(containsString("id=\"delete-confirm\"")))
   .andExpect(content().string(containsString("&lt;name&gt;"))).andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")))
   .andExpect(content().string(not(containsString("<script>alert(1)</script>"))));
 }
 @Test void htmlNeverContainsPasswordOrHashIncludingInvalidSubmission() throws Exception {
  when(service.all()).thenReturn(List.of(record()));when(service.get(2L)).thenReturn(record());
  for(String path : List.of("/users", "/users/new", "/users/2", "/users/2/edit")) {
   mvc.perform(get(path).with(user(principal("ADMIN")))).andExpect(status().isOk())
    .andExpect(content().string(not(containsString("hidden-hash"))))
    .andExpect(content().string(not(containsString("plain-sensitive-test"))));
  }
  mvc.perform(post("/users").with(user(principal("ADMIN"))).with(csrf()).param("username","staff").param("name","").param("role","USER").param("password","plain-sensitive-test").param("passwordConfirmation","plain-sensitive-test"))
   .andExpect(status().isOk()).andExpect(content().string(not(containsString("plain-sensitive-test"))));
 }
 @Test void passwordChangeAccessValidationAndSecrets() throws Exception {
  when(service.get(2L)).thenReturn(record());
  mvc.perform(get("/users/2/password").with(user(principal("USER")))).andExpect(status().isForbidden());
  mvc.perform(post("/users/2/password").with(user(principal("USER"))).with(csrf())).andExpect(status().isForbidden());
  mvc.perform(post("/users/2/password").with(user(principal("ADMIN")))).andExpect(status().isForbidden());
  mvc.perform(get("/users/2/password").with(user(principal("ADMIN")))).andExpect(status().isOk()).andExpect(content().string(not(containsString("hidden-hash"))));
  mvc.perform(post("/users/2/password").with(user(principal("ADMIN"))).with(csrf()).param("newPassword","あ".repeat(25)).param("confirmation","secret-confirm"))
   .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("passwordChangeForm","newPassword","confirmation"))
   .andExpect(content().string(not(containsString("secret-confirm")))).andExpect(content().string(not(containsString("あ".repeat(25)))));
  mvc.perform(post("/users/2/password").with(user(principal("ADMIN"))).with(csrf()).param("newPassword","long-password").param("confirmation","long-password"))
   .andExpect(redirectedUrl("/users/2"));
  verify(service).changePassword(2L,1L,null,"long-password");
  when(service.get(1L)).thenReturn(record());
  mvc.perform(post("/users/1/password").with(user(principal("ADMIN"))).with(csrf()).param("newPassword","short").param("confirmation","different"))
   .andExpect(model().attributeHasFieldErrors("passwordChangeForm","currentPassword","newPassword","confirmation"));
 }
}
