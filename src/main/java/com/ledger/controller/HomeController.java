package com.ledger.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class HomeController {
    
    @GetMapping("/")
    public String home() {
        return "index";
    }
    
    @GetMapping("/dashboard")
    public String dashboard() {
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
    
    @GetMapping("/person/{id}")
    public String personDetail(@PathVariable Long id) {
        return "person-detail";
    }
    
    @GetMapping("/download-history")
    public String downloadHistory() {
        return "download-history";
    }
}

