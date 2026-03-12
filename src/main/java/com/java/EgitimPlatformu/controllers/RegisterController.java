package com.java.EgitimPlatformu.controllers;

import com.java.EgitimPlatformu.models.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;

@Controller
public class RegisterController {

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public RegisterController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@ModelAttribute("user") User user, 
                               @RequestParam("tcKimlikNo") String tcKimlikNo,
                               RedirectAttributes redirectAttributes) {
        try {
            // Kayıt tarihini ayarla
            LocalDateTime kayitTarihi = LocalDateTime.now();
            
            // TC Kimlik Numarasını byte[] olarak dönüştür
            byte[] encryptedTCNo = null;
            if (tcKimlikNo != null && !tcKimlikNo.isEmpty()) {
                encryptedTCNo = tcKimlikNo.getBytes(StandardCharsets.UTF_8);
            }
            
            // Doğrudan SQL sorgusu ile kullanıcıyı kaydet
            String sql = "INSERT INTO [user] (ad, soyad, email, sifre, kayit_tarihi, rol_id, EncryptedTCNo) VALUES (?, ?, ?, ?, ?, ?, ?)"; 
            
            jdbcTemplate.update(sql, 
                user.getAd(), 
                user.getSoyad(), 
                user.getEmail(), 
                user.getSifre(), 
                Timestamp.valueOf(kayitTarihi), 
                2, // Öğrenci rol_id = 2
                encryptedTCNo
            );
            
            // Başarı mesajı ekle
            redirectAttributes.addFlashAttribute("successMessage", "Kaydınız başarıyla oluşturuldu!");
            return "redirect:/register?success";
        } catch (Exception e) {
            // Hata durumunda log ve hata mesajı
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Kayıt sırasında bir hata oluştu: " + e.getMessage());
            return "redirect:/register?error";
        }
    }
}
