package com.example.Ecommerce.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    
    @GetMapping("/")
    public String root() {
        return "redirect:/index.html";
    }
    
    @GetMapping("/home")
    public String home() {
        return "redirect:/index.html";
    }
}
