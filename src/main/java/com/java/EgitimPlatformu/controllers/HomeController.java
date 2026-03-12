package com.java.EgitimPlatformu.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("title", "Eğitim Platformu");
        model.addAttribute("message", "Eğitim Platformuna Hoş Geldiniz");
        return "index";
    }
}
