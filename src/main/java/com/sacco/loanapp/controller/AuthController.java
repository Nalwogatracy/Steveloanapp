
package com.sacco.loanapp.controller;



import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    @GetMapping("/login")
    public String login() {
        return "login"; // renders src/main/resources/templates/login.html
    }

    @GetMapping("/dashboard")
    public String dashboardRedirect(Authentication auth) {
        if (auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN"))) {
            return "redirect:/admin/dashboard";
        } else {
            return "redirect:/member/dashboard";
        }
    }

}

