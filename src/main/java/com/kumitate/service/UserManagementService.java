package com.kumitate.service;

import com.kumitate.form.UserForm;
import com.kumitate.mapper.UserMapper;
import com.kumitate.model.User;
import com.kumitate.security.AccountRevisions;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class UserManagementService {
    private final UserMapper mapper;
    private final PasswordEncoder encoder;
    private final AccountRevisions revisions;
    public UserManagementService(UserMapper mapper, PasswordEncoder encoder, AccountRevisions revisions) { this.mapper=mapper; this.encoder=encoder; this.revisions=revisions; }
    public List<User> all(){return mapper.findAll();}
    public User get(Long id){User user=mapper.findById(id); if(user==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND); return user;}
    private User actor(Long id){User user=mapper.findById(id); if(user==null) throw new ResponseStatusException(HttpStatus.FORBIDDEN); return user;}
    public boolean duplicate(String username, Long id){User existing=mapper.findByUsername(username); return existing!=null && !existing.getId().equals(id);}
    @Transactional
    public Long create(UserForm form, Long actorId){
        User actor=actor(actorId); User user=new User(); copy(form,user); user.setPasswordHash(encoder.encode(form.getPassword()));
        user.setCreatedBy(actor.getId()); user.setUpdatedBy(actor.getId()); mapper.insert(user); return user.getId();
    }
    @Transactional
    public void update(Long id, UserForm form, Long actorId){
        List<User> locked=mapper.lockAllUsers(); User actor=actor(actorId); User target=get(id);
        if(id.equals(actor.getId()) && !target.getRole().equals(form.getRole())) throw new RuleException("自分自身の権限は変更できません。");
        if("ADMIN".equals(target.getRole()) && !"ADMIN".equals(form.getRole()) && locked.stream().filter(u -> "ADMIN".equals(u.getRole())).count() <= 1) throw new RuleException("管理者は1名以上必要です。");
        boolean revoke = !target.getUsername().equals(form.getUsername()) || !target.getRole().equals(form.getRole());
        copy(form,target); target.setUpdatedBy(actor.getId()); mapper.update(target);
        if (revoke) revisions.revokeAfterCommit(id);
    }
    @Transactional
    public void delete(Long id, Long actorId){
        List<User> locked=mapper.lockAllUsers(); User actor=actor(actorId); User target=get(id);
        if(id.equals(actor.getId())) throw new RuleException("自分自身は削除できません。");
        if("ADMIN".equals(target.getRole()) && locked.stream().filter(u -> "ADMIN".equals(u.getRole())).count() <= 1) throw new RuleException("管理者は1名以上必要です。");
        if(mapper.countAssignments(id)>0) throw new RuleException("担当案件またはタスクがあるユーザーは削除できません。");
        mapper.delete(id);
        revisions.revokeAfterCommit(id);
    }
    @Transactional
    public void changePassword(Long id, Long actorId, String currentPassword, String newPassword) {
        mapper.lockAllUsers();
        User actor = actor(actorId);
        if (!"ADMIN".equals(actor.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        User target = get(id);
        if (id.equals(actorId) && (currentPassword == null || !encoder.matches(currentPassword, target.getPasswordHash())))
            throw new RuleException("現在のパスワードが正しくありません。");
        mapper.updatePassword(id, encoder.encode(newPassword), actorId);
        revisions.revokeAfterCommit(id);
    }
    private void copy(UserForm form, User user){user.setUsername(form.getUsername()); user.setName(form.getName()); user.setEmail(form.getEmail()); user.setRole(form.getRole());}
    public static class RuleException extends RuntimeException { public RuleException(String message){super(message);} }
}
