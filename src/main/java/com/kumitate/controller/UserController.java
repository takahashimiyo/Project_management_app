package com.kumitate.controller;

import com.kumitate.form.UserForm;
import com.kumitate.model.User;
import com.kumitate.security.KumitateUser;
import com.kumitate.service.UserManagementService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/users")
public class UserController {
    private final UserManagementService service;
    public UserController(UserManagementService service){this.service=service;}
    @ModelAttribute void layout(@AuthenticationPrincipal KumitateUser user, Model model){model.addAttribute("displayName",user.getDisplayName()); model.addAttribute("roleLabel",user.getRoleLabel()); model.addAttribute("isAdmin",true); model.addAttribute("activeMenu","users");}
    @GetMapping public String list(Model model){model.addAttribute("users",service.all()); return "users/list";}
    @GetMapping("/new") public String newForm(Model model){model.addAttribute("userForm",new UserForm()); model.addAttribute("editing",false); return "users/form";}
    @GetMapping("/{id}") public String detail(@PathVariable Long id, @AuthenticationPrincipal KumitateUser actor, Model model){model.addAttribute("record",service.get(id)); model.addAttribute("isSelf",id.equals(actor.getId())); return "users/detail";}
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id, Model model){User u=service.get(id); UserForm f=new UserForm(); f.setUsername(u.getUsername()); f.setName(u.getName()); f.setEmail(u.getEmail()); f.setRole(u.getRole()); model.addAttribute("userForm",f); model.addAttribute("editing",true); model.addAttribute("id",id); return "users/form";}
    @PostMapping public String create(@Valid @ModelAttribute UserForm userForm, BindingResult errors, @AuthenticationPrincipal KumitateUser actor, Model model, RedirectAttributes flash){
        String password=userForm.getPassword();
        if(password==null || password.isBlank() || password.codePointCount(0,password.length())<8 || password.getBytes(StandardCharsets.UTF_8).length>72) errors.rejectValue("password","invalid","パスワードは8文字以上、UTF-8で72バイト以内で入力してください。");
        if(!Objects.equals(password,userForm.getPasswordConfirmation()) || userForm.getPasswordConfirmation()==null) errors.rejectValue("passwordConfirmation","mismatch","確認用パスワードが一致しません。");
        duplicate(userForm,null,errors);
        if(!errors.hasErrors()) try {Long id=service.create(userForm,actor.getId()); flash.addFlashAttribute("success","ユーザーを登録しました。"); return "redirect:/users/"+id;} catch(DataIntegrityViolationException ex){errors.reject("database","登録できませんでした。ログインIDや入力内容を確認してください。");}
        userForm.setPassword(null); userForm.setPasswordConfirmation(null); model.addAttribute("editing",false); return "users/form";
    }
    @PostMapping("/{id}/update") public String update(@PathVariable Long id, @Valid @ModelAttribute UserForm userForm, BindingResult errors, @AuthenticationPrincipal KumitateUser actor, Model model, RedirectAttributes flash){
        service.get(id); duplicate(userForm,id,errors);
        if(!errors.hasErrors()) try {service.update(id,userForm,actor.getId()); flash.addFlashAttribute("success","ユーザー情報を更新しました。"); return "redirect:/users/"+id;} catch(UserManagementService.RuleException ex){errors.reject("rule",ex.getMessage());} catch(DataIntegrityViolationException ex){errors.reject("database","更新できませんでした。ログインIDや入力内容を確認してください。");}
        model.addAttribute("editing",true); model.addAttribute("id",id); return "users/form";
    }
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id, @AuthenticationPrincipal KumitateUser actor, RedirectAttributes flash){
        try {service.delete(id,actor.getId()); flash.addFlashAttribute("success","ユーザーを削除しました。"); return "redirect:/users";} catch(UserManagementService.RuleException ex){flash.addFlashAttribute("error",ex.getMessage());} catch(DataIntegrityViolationException ex){flash.addFlashAttribute("error","関連データがあるため削除できません。");} return "redirect:/users/"+id;
    }
    private void duplicate(UserForm form, Long id, BindingResult errors){if(form.getUsername()!=null && !errors.hasFieldErrors("username") && service.duplicate(form.getUsername(),id)) errors.rejectValue("username","duplicate","このログインIDは既に使用されています。");}
}
