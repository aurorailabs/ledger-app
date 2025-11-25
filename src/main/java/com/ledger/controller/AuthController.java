package com.ledger.controller;

import com.ledger.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {
    
    @Autowired
    private UserService userService;
    
    // Root mapping handled by HomeController for authenticated users
    // Only redirect to welcome if not authenticated (handled by security config)
    
    @GetMapping("/welcome")
    public String welcome(Model model) {
        boolean isFirstUser = userService.isFirstUser();
        model.addAttribute("isFirstUser", isFirstUser);
        return "welcome";
    }
    
    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error,
                       @RequestParam(required = false) String logout,
                       @RequestParam(required = false) String expired,
                       Model model) {
        if (error != null) {
            model.addAttribute("error", "Invalid username or password. Please try again.");
        }
        if (logout != null) {
            model.addAttribute("message", "You have been successfully logged out.");
        }
        if (expired != null) {
            model.addAttribute("error", "Your session has expired. Please login again.");
        }
        return "login";
    }
    
    @PostMapping("/register")
    public String register(@RequestParam String username,
                          @RequestParam String password,
                          @RequestParam String confirmPassword,
                          RedirectAttributes redirectAttributes) {
        try {
            // Validate passwords match
            if (!password.equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("error", "Passwords do not match.");
                return "redirect:/welcome";
            }
            
            // Create user
            userService.createUser(username, password);
            redirectAttributes.addFlashAttribute("success", 
                "User account created successfully! Please login with your credentials.");
            return "redirect:/login";
            
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/welcome";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", 
                "An error occurred while creating the account. Please try again.");
            return "redirect:/welcome";
        }
    }
    
    // Login is handled by Spring Security formLogin, this endpoint is not needed
    // But we can add a session timeout listener if needed
    
    @GetMapping("/logout")
    public String logout(HttpServletRequest request, HttpServletResponse response) {
        org.springframework.security.core.Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            new SecurityContextLogoutHandler().logout(request, response, auth);
        }
        return "redirect:/login?logout=true";
    }
}

