package com.kumitate;

import com.kumitate.form.UserForm;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.service.UserManagementService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import com.kumitate.security.KumitateUser;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest @Transactional
@EnabledIfEnvironmentVariable(named="KUMITATE_DB_TEST",matches="true")
class UserManagementDatabaseTest {
 @Autowired UserMapper mapper; @Autowired UserManagementService service; @Autowired PasswordEncoder encoder; @Autowired WebApplicationContext context;
 @Test void selfDeletePostIsRejectedAndAdministratorRemains() throws Exception {
  User admin=mapper.findByUsername("admin");assertNotNull(admin);Long id=admin.getId();
  var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
  mvc.perform(post("/users/{id}/delete",id).with(user(new KumitateUser(admin))).with(csrf()))
   .andExpect(redirectedUrl("/users/"+id)).andExpect(flash().attribute("error","自分自身は削除できません。"));
  User after=mapper.findById(id);assertNotNull(after);assertEquals(admin.getUsername(),after.getUsername());assertEquals("ADMIN",after.getRole());
 }
 @Test void crudAndForeignKeyRulesRollBack(){
  User admin=mapper.findByUsername("admin"); assertNotNull(admin);
  UserForm form=new UserForm();form.setUsername("test_"+UUID.randomUUID().toString().replace("-", ""));form.setName("テスト");form.setRole("USER");form.setPassword("password123");
  Long id=service.create(form,admin.getId());User created=mapper.findById(id);String hash=created.getPasswordHash();assertTrue(encoder.matches("password123",hash));
  assertTrue(service.duplicate(form.getUsername().toUpperCase(),null));
  form.setName("変更後");service.update(id,form,admin.getId());assertEquals("変更後",mapper.findById(id).getName());assertEquals(hash,mapper.findById(id).getPasswordHash());
  service.delete(id,admin.getId());assertNull(mapper.findById(id));
  User assigned=mapper.findByUsername("staff01");assertNotNull(assigned);assertThrows(UserManagementService.RuleException.class,()->service.delete(assigned.getId(),admin.getId()));
 }
 @Test void passwordUpdatePersistsBcryptAndRollsBack(){
  User admin=mapper.findByUsername("admin"); assertNotNull(admin);
  UserForm form=new UserForm(); form.setUsername("test_"+UUID.randomUUID().toString().replace("-", "")); form.setName("テスト"); form.setRole("USER"); form.setPassword("old-password");
  Long id=service.create(form,admin.getId());
  service.changePassword(id,admin.getId(),null,"new-password");
  String hash=mapper.findById(id).getPasswordHash();
  assertTrue(encoder.matches("new-password",hash)); assertFalse(encoder.matches("old-password",hash));
 }
 @Test void changedPasswordControlsActualLogin() throws Exception {
  User admin=mapper.findByUsername("admin");
  UserForm form=new UserForm(); form.setUsername("test_"+UUID.randomUUID().toString().replace("-", "")); form.setName("テスト"); form.setRole("USER"); form.setPassword("old-password");
  Long id=service.create(form,admin.getId()); service.changePassword(id,admin.getId(),null,"new-password");
  var mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
  mvc.perform(post("/login").with(csrf()).param("username",form.getUsername()).param("password","old-password")).andExpect(redirectedUrl("/login?error"));
  mvc.perform(post("/login").with(csrf()).param("username",form.getUsername()).param("password","new-password")).andExpect(redirectedUrl("/dashboard"));
 }
}
