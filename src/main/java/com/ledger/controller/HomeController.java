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
    
    @GetMapping("/add-person")
    public String addPerson() {
        return "add-person";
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

