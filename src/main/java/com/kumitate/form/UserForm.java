package com.kumitate.form;

import jakarta.validation.constraints.*;
import java.util.Locale;

public class UserForm {
    @NotBlank(message="ログインIDを入力してください")
    @Size(max=50, message="ログインIDは50文字以内で入力してください")
    @Pattern(regexp="[a-z0-9_-]+", message="半角英数字・ハイフン・アンダースコアで入力してください")
    private String username;
    @NotBlank(message="氏名を入力してください") @Size(max=50, message="氏名は50文字以内で入力してください")
    private String name;
    @Size(max=254, message="メールアドレスは254文字以内で入力してください") @Email(message="メールアドレスの形式が正しくありません")
    private String email;
    @NotNull(message="権限を選択してください") @Pattern(regexp="ADMIN|USER", message="権限を選択してください")
    private String role;
    private String password;
    private String passwordConfirmation;
    public String getUsername(){return username;}
    public void setUsername(String value){username=value == null ? null : value.trim().toLowerCase(Locale.ROOT);}
    public String getName(){return name;}
    public void setName(String value){name=value == null ? null : value.trim();}
    public String getEmail(){return email;}
    public void setEmail(String value){email=value == null || value.trim().isEmpty() ? null : value.trim();}
    public String getRole(){return role;}
    public void setRole(String value){role=value;}
    public String getPassword(){return password;}
    public void setPassword(String value){password=value;}
    public String getPasswordConfirmation(){return passwordConfirmation;}
    public void setPasswordConfirmation(String value){passwordConfirmation=value;}
}
