package com.ledger.controller;

import com.ledger.entity.User;
import com.ledger.repository.PaymentRepository;
import com.ledger.repository.PersonRepository;
import com.ledger.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

@Controller
public class HomeController {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private PaymentRepository paymentRepository;
    
    @Autowired
    private PersonRepository personRepository;
    
    @GetMapping("/")
    public String home() {
        return "index";
    }
    
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            String username = authentication.getName();
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                model.addAttribute("username", user.getUsername());
                LocalDateTime lastLogin = user.getLastLogin();
                if (lastLogin != null) {
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
                    model.addAttribute("lastLogin", lastLogin.format(formatter));
                } else {
                    model.addAttribute("lastLogin", "Never");
                }
            } else {
                model.addAttribute("username", username);
                model.addAttribute("lastLogin", "Never");
            }
        } else {
            model.addAttribute("username", "User");
            model.addAttribute("lastLogin", "Never");
        }
        
        // Load dashboard statistics
        long totalPersons = personRepository.countNotDeleted();
        long totalPayments = paymentRepository.countAllPayments();
        BigDecimal totalBalance = paymentRepository.calculateTotalBalanceAll();
        BigDecimal totalGoldBalance = paymentRepository.calculateTotalGoldBalance();
        
        model.addAttribute("totalPersons", totalPersons);
        model.addAttribute("totalPayments", totalPayments);
        
        // Format total balance as currency
        if (totalBalance != null) {
            model.addAttribute("totalBalance", String.format("₹%,.2f", totalBalance.doubleValue()));
        } else {
            model.addAttribute("totalBalance", "₹0.00");
        }
        
        // Format total gold balance with 3 decimal places
        if (totalGoldBalance != null) {
            model.addAttribute("totalGoldBalance", String.format("%,.3f", totalGoldBalance.doubleValue()));
        } else {
            model.addAttribute("totalGoldBalance", "0.000");
        }
        
        return "dashboard";
    }
    
    @GetMapping("/add-person")
    public String addPerson() {
        return "add-person";
    }
    
    @GetMapping("/persons")
    public String persons() {
        return "persons-list";
    }
    
    @GetMapping("/edit-person/{id}")
    public String editPerson(@PathVariable Long id) {
        return "edit-person";
    }
    
    @GetMapping("/add-payment")
    public String addPayment() {
        return "add-payment";
    }
    
    @GetMapping("/edit-payment/{id}")
    public String editPayment(@PathVariable Long id) {
        return "edit-payment";
    }
    
    @GetMapping("/person/{id}")
    public String personDetail(@PathVariable Long id) {
        return "person-detail";
    }
    
    @GetMapping("/download-history")
    public String downloadHistory() {
        return "download-history";
    }
}

