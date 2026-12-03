package com.kumitate.controller;

import com.kumitate.security.KumitateUser;
import com.kumitate.service.DashboardService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class HomeController {
    private final DashboardService dashboardService;
    public HomeController(DashboardService dashboardService) { this.dashboardService = dashboardService; }
    @GetMapping("/") public String home() { return "redirect:/dashboard"; }
    @GetMapping("/login") public String login(Authentication authentication, jakarta.servlet.http.HttpSession session, Model model) {
        Object username = session.getAttribute("loginUsername");
        if (username != null) { model.addAttribute("username", username); session.removeAttribute("loginUsername"); }
        return authentication != null && authentication.isAuthenticated() ? "redirect:/dashboard" : "login";
    }
    @PostMapping("/login") public String invalidLogin() { return "login"; }
    @GetMapping("/dashboard") public String dashboard(@AuthenticationPrincipal KumitateUser user, HttpServletRequest request, Model model) {
        String[] dues = request.getParameterValues("due"), assignees = request.getParameterValues("assignee");
        if ((dues != null && dues.length != 1) || (assignees != null && assignees.length != 1)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String due = dues == null ? "all" : dues[0];
        String assignee = assignees == null ? "all" : assignees[0];
        if (!Set.of("all", "overdue", "today", "upcoming").contains(due) || !assignee.matches("all|me|[1-9][0-9]{0,18}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        com.kumitate.dto.DashboardData data;
        try { data = dashboardService.getDashboard(user.getId(), due, assignee); }
        catch (IllegalArgumentException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST); }
        model.addAttribute("dashboard", data);
        model.addAttribute("currentDate", data.date());
        model.addAttribute("displayName", user.getDisplayName());
        model.addAttribute("roleLabel", user.getRoleLabel());
        model.addAttribute("isAdmin", user.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")));
        return "dashboard";
    }
}
