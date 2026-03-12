package com.java.EgitimPlatformu.controllers;

import com.java.EgitimPlatformu.models.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import java.sql.ResultSet;
import java.sql.SQLException;

@Controller
public class LoginController {

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public LoginController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/login")
    public String showLoginForm() {
        return "login";
    }

    @PostMapping("/login")
    public String loginUser(@RequestParam("email") String email,
                            @RequestParam("sifre") String sifre,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        try {
            // Kullanıcıyı e-posta ve şifre ile sorgula
            String sql = "SELECT u.*, r.rol_adi FROM [user] u JOIN rol r ON u.rol_id = r.rol_id WHERE u.email = ? AND u.sifre = ?";
            
            User user = jdbcTemplate.queryForObject(sql, new Object[]{email, sifre}, new RowMapper<User>() {
                @Override
                public User mapRow(ResultSet rs, int rowNum) throws SQLException {
                    User user = new User();
                    user.setUserId(rs.getInt("user_id"));
                    user.setAd(rs.getString("ad"));
                    user.setSoyad(rs.getString("soyad"));
                    user.setEmail(rs.getString("email"));
                    user.setSifre(rs.getString("sifre"));
                    user.setKayitTarihi(rs.getTimestamp("kayit_tarihi").toLocalDateTime());
                    
                    // Rol bilgilerini ayarla
                    int rolId = rs.getInt("rol_id");
                    
                    // Kullanıcı oturumunu başlat
                    session.setAttribute("userId", user.getUserId());
                    session.setAttribute("userAd", user.getAd());
                    session.setAttribute("userSoyad", user.getSoyad());
                    session.setAttribute("userEmail", user.getEmail());
                    session.setAttribute("userRolId", rolId);
                    
                    return user;
                }
            });
            
            // Rol ID'sine göre yönlendirme yap
            int rolId = (int) session.getAttribute("userRolId");
            
            if (rolId == 1) {
                // Yönetici
                return "redirect:/admin";
            } else if (rolId == 2) {
                // Öğrenci
                return "redirect:/ogrenci";
            } else if (rolId == 3) {
                // Eğitmen
                return "redirect:/egitmen";
            } else {
                // Tanımlanmamış rol
                session.invalidate();
                redirectAttributes.addFlashAttribute("errorMessage", "Geçersiz kullanıcı rolü!");
                return "redirect:/login?error";
            }
            
        } catch (Exception e) {
            // Hata durumunda
            redirectAttributes.addFlashAttribute("errorMessage", "E-posta veya şifre hatalı!");
            return "redirect:/login?error";
        }
    }
    
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}
