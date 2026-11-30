package com.kumitate.service;

import com.kumitate.form.UserForm;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class UserManagementServiceTest {
 UserMapper mapper=mock(UserMapper.class); BCryptPasswordEncoder encoder=new BCryptPasswordEncoder(); UserManagementService service=new UserManagementService(mapper,encoder,mock(com.kumitate.security.AccountRevisions.class));
 User u(long id,String role){User u=new User();u.setId(id);u.setUsername("u"+id);u.setName("名前");u.setRole(role);u.setPasswordHash("existing-hash");return u;}
 UserForm form(String role){UserForm f=new UserForm();f.setUsername("new");f.setName("名前");f.setRole(role);f.setPassword("password123");return f;}
 @Test void createHashesAndUpdatePreservesPassword(){
  User admin=u(1,"ADMIN"), target=u(2,"USER");when(mapper.findById(1L)).thenReturn(admin);when(mapper.findById(2L)).thenReturn(target);when(mapper.lockAllUsers()).thenReturn(List.of(admin,target));
  service.create(form("USER"),1L);verify(mapper).insert(argThat(x->encoder.matches("password123",x.getPasswordHash()) && !x.getPasswordHash().equals("password123")));
  service.update(2L,form("USER"),1L);verify(mapper).update(argThat(x->x.getPasswordHash().equals("existing-hash")));
 }
 @Test void protectsSelfLastAdminAndAssignments(){
  User admin=u(1,"ADMIN"), other=u(2,"USER");when(mapper.findById(1L)).thenReturn(admin);when(mapper.findById(2L)).thenReturn(other);when(mapper.lockAllUsers()).thenReturn(List.of(admin,other));
  assertThrows(UserManagementService.RuleException.class,()->service.delete(1L,1L));
  assertThrows(UserManagementService.RuleException.class,()->service.update(1L,form("USER"),1L));
  when(mapper.countAssignments(2L)).thenReturn(1);assertThrows(UserManagementService.RuleException.class,()->service.delete(2L,1L));verify(mapper,never()).delete(any());
  when(mapper.findById(2L)).thenReturn(admin); when(mapper.findById(1L)).thenReturn(other);
  assertThrows(UserManagementService.RuleException.class,()->service.delete(2L,1L));
 }
 @Test void lastAdministratorCannotBeDeletedOrDemoted(){
  User actor=u(1,"USER"), last=u(2,"ADMIN");when(mapper.findById(1L)).thenReturn(actor);when(mapper.findById(2L)).thenReturn(last);when(mapper.lockAllUsers()).thenReturn(List.of(actor,last));
  assertEquals("管理者は1名以上必要です。",assertThrows(UserManagementService.RuleException.class,()->service.delete(2L,1L)).getMessage());
  assertEquals("管理者は1名以上必要です。",assertThrows(UserManagementService.RuleException.class,()->service.update(2L,form("USER"),1L)).getMessage());
  verify(mapper,never()).delete(any());verify(mapper,never()).update(any());
 }
 @Test void passwordChangeVerifiesCurrentAndHashesNewPassword(){
  User admin=u(1,"ADMIN"), target=u(2,"USER"); admin.setPasswordHash(encoder.encode("old-password"));
  when(mapper.findById(1L)).thenReturn(admin); when(mapper.findById(2L)).thenReturn(target);
  assertThrows(UserManagementService.RuleException.class,()->service.changePassword(1L,1L,"wrong","new-password"));
  verify(mapper,never()).updatePassword(anyLong(),anyString(),anyLong());
  service.changePassword(1L,1L,"old-password","new-password");
  verify(mapper).updatePassword(eq(1L),argThat(hash -> encoder.matches("new-password",hash) && !encoder.matches("old-password",hash)),eq(1L));
  service.changePassword(2L,1L,null,"new-password");
  verify(mapper).updatePassword(eq(2L),argThat(hash -> encoder.matches("new-password",hash)),eq(1L));
  when(mapper.findById(1L)).thenReturn(target);
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.changePassword(2L,1L,null,"new-password"));
 }
}
