package com.kumitate.controller;

import com.kumitate.security.KumitateUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class HomeController {
    @GetMapping("/") public String home() { return "redirect:/dashboard"; }
    @GetMapping("/login") public String login(Authentication authentication, jakarta.servlet.http.HttpSession session, Model model) {
        Object username = session.getAttribute("loginUsername");
        if (username != null) { model.addAttribute("username", username); session.removeAttribute("loginUsername"); }
        return authentication != null && authentication.isAuthenticated() ? "redirect:/dashboard" : "login";
    }
    @PostMapping("/login") public String invalidLogin() { return "login"; }
    @GetMapping("/dashboard") public String dashboard(@AuthenticationPrincipal KumitateUser user, Model model) {
        model.addAttribute("displayName", user.getDisplayName());
        model.addAttribute("roleLabel", user.getRoleLabel());
        model.addAttribute("isAdmin", user.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")));
        return "dashboard";
    }
}
