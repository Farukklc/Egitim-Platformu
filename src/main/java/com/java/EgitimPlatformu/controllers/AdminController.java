package com.java.EgitimPlatformu.controllers;

import com.java.EgitimPlatformu.models.Ders;
import com.java.EgitimPlatformu.models.Kategori;
import com.java.EgitimPlatformu.models.LogKayitlari;
import com.java.EgitimPlatformu.models.Modul;
import com.java.EgitimPlatformu.models.User;
import com.java.EgitimPlatformu.models.Video;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

@Controller
public class AdminController {

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public AdminController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/admin")
    public String adminPanel(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 1) {
            // Yetkisiz erişim
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }
        
        // Kullanıcı bilgilerini getir
        String sql = "SELECT * FROM [user] WHERE user_id = ?";
        
        User user = jdbcTemplate.queryForObject(sql, new Object[]{userId}, new RowMapper<User>() {
            @Override
            public User mapRow(ResultSet rs, int rowNum) throws SQLException {
                User user = new User();
                user.setUserId(rs.getInt("user_id"));
                user.setAd(rs.getString("ad"));
                user.setSoyad(rs.getString("soyad"));
                user.setEmail(rs.getString("email"));
                return user;
            }
        });
        
        model.addAttribute("user", user);
        
        // Öğrenci listesini getir (rol_id = 2 olan kullanıcılar)
        List<User> ogrenciler = jdbcTemplate.query(
            "SELECT * FROM [user] WHERE rol_id = 2 ORDER BY user_id DESC",
            (rs, rowNum) -> {
                User ogrenci = new User();
                ogrenci.setUserId(rs.getInt("user_id"));
                ogrenci.setAd(rs.getString("ad"));
                ogrenci.setSoyad(rs.getString("soyad"));
                ogrenci.setEmail(rs.getString("email"));
                ogrenci.setKayitTarihi(rs.getTimestamp("kayit_tarihi").toLocalDateTime());
                try {
                    byte[] encryptedTCNo = rs.getBytes("EncryptedTCNo");
                    if (encryptedTCNo != null) {
                        ogrenci.setEncryptedTCNo(encryptedTCNo);
                    }
                } catch (Exception e) {
                    // TC Kimlik numarası alanı bulunamadı veya boş
                }
                return ogrenci;
            }
        );
        
        model.addAttribute("ogrenciler", ogrenciler);
        
        // Eğitmen listesini getir (rol_id = 3 olan kullanıcılar)
        List<User> egitmenler = jdbcTemplate.query(
            "SELECT * FROM [user] WHERE rol_id = 3 ORDER BY user_id DESC",
            (rs, rowNum) -> {
                User egitmen = new User();
                egitmen.setUserId(rs.getInt("user_id"));
                egitmen.setAd(rs.getString("ad"));
                egitmen.setSoyad(rs.getString("soyad"));
                egitmen.setEmail(rs.getString("email"));
                egitmen.setKayitTarihi(rs.getTimestamp("kayit_tarihi").toLocalDateTime());
                try {
                    byte[] encryptedTCNo = rs.getBytes("EncryptedTCNo");
                    if (encryptedTCNo != null) {
                        egitmen.setEncryptedTCNo(encryptedTCNo);
                    }
                } catch (Exception e) {
                    // TC Kimlik numarası alanı bulunamadı veya boş
                }
                return egitmen;
            }
        );
        
        model.addAttribute("egitmenler", egitmenler);
        
        // Kategori listesini getir
        List<Kategori> kategoriler = jdbcTemplate.query(
            "SELECT * FROM kategori ORDER BY kategori_id",
            (rs, rowNum) -> {
                Kategori kategori = new Kategori();
                kategori.setKategoriId(rs.getInt("kategori_id"));
                kategori.setKategoriAdi(rs.getString("kategori_adi"));
                // Açıklama alanı veritabanında yok, bu yüzden null olarak bırakıyoruz
                kategori.setAciklama(null);
                return kategori;
            }
        );
        
        model.addAttribute("kategoriler", kategoriler);
        
        // Tüm dersleri getir
        List<Ders> dersler = jdbcTemplate.query(
            "SELECT d.ders_id, d.ders_adi, d.kategori_id, d.user_id, k.kategori_adi, u.ad, u.soyad " +
            "FROM ders d " +
            "JOIN kategori k ON d.kategori_id = k.kategori_id " +
            "JOIN [user] u ON d.user_id = u.user_id " +
            "ORDER BY d.ders_id DESC",
            (rs, rowNum) -> {
                Ders ders = new Ders();
                ders.setDersId(rs.getInt("ders_id"));
                ders.setDersAdi(rs.getString("ders_adi"));
                
                Kategori kategori = new Kategori();
                kategori.setKategoriId(rs.getInt("kategori_id"));
                kategori.setKategoriAdi(rs.getString("kategori_adi"));
                ders.setKategori(kategori);
                
                User egitmen = new User();
                egitmen.setUserId(rs.getInt("user_id"));
                egitmen.setAd(rs.getString("ad"));
                egitmen.setSoyad(rs.getString("soyad"));
                ders.setUser(egitmen);
                
                return ders;
            }
        );
        
        model.addAttribute("dersler", dersler);
        
        // Tüm modülleri getir
        List<Modul> moduller = jdbcTemplate.query(
            "SELECT m.modul_id, m.modul_adi, m.ders_id, d.ders_adi " +
            "FROM modul m " +
            "JOIN ders d ON m.ders_id = d.ders_id " +
            "ORDER BY m.modul_id DESC",
            (rs, rowNum) -> {
                Modul modul = new Modul();
                modul.setModulId(rs.getInt("modul_id"));
                modul.setModulAdi(rs.getString("modul_adi"));
                
                Ders ders = new Ders();
                ders.setDersId(rs.getInt("ders_id"));
                ders.setDersAdi(rs.getString("ders_adi"));
                modul.setDers(ders);
                
                return modul;
            }
        );
        
        model.addAttribute("moduller", moduller);
        
        // Tüm videoları getir
        List<Video> videolar = jdbcTemplate.query(
            "SELECT v.video_id, v.video_adi, v.video_url, v.modul_id, v.ders_id, " +
            "m.modul_adi, d.ders_adi " +
            "FROM video v " +
            "JOIN modul m ON v.modul_id = m.modul_id " +
            "JOIN ders d ON v.ders_id = d.ders_id " +
            "ORDER BY v.video_id DESC",
            (rs, rowNum) -> {
                Video video = new Video();
                video.setVideoId(rs.getInt("video_id"));
                video.setVideoAdi(rs.getString("video_adi"));
                video.setVideoUrl(rs.getString("video_url"));
                
                Modul modul = new Modul();
                modul.setModulId(rs.getInt("modul_id"));
                modul.setModulAdi(rs.getString("modul_adi"));
                video.setModul(modul);
                
                Ders ders = new Ders();
                ders.setDersId(rs.getInt("ders_id"));
                ders.setDersAdi(rs.getString("ders_adi"));
                video.setDers(ders);
                
                return video;
            }
        );
        
        model.addAttribute("videolar", videolar);
        
        // Tüm logları getir
        List<LogKayitlari> loglar = jdbcTemplate.query(
            "SELECT l.log_id, l.tablo_adi, l.islem_turu, l.aciklama, l.user_id, l.tarih, u.ad, u.soyad " +
            "FROM log_kayitlari l " +
            "LEFT JOIN [user] u ON l.user_id = u.user_id " +
            "ORDER BY l.tarih DESC",
            (rs, rowNum) -> {
                LogKayitlari log = new LogKayitlari();
                log.setLogId(rs.getInt("log_id"));
                log.setTabloAdi(rs.getString("tablo_adi"));
                log.setIslemTuru(rs.getString("islem_turu"));
                log.setAciklama(rs.getString("aciklama"));
                log.setTarih(rs.getTimestamp("tarih").toLocalDateTime());
                
                int userIdValue = rs.getInt("user_id");
                if (!rs.wasNull()) {
                    User userObj = new User();
                    userObj.setUserId(userIdValue);
                    userObj.setAd(rs.getString("ad"));
                    userObj.setSoyad(rs.getString("soyad"));
                    log.setUser(userObj);
                }
                
                return log;
            }
        );
        
        model.addAttribute("loglar", loglar);
        
        // Tüm kullanıcıları getir (log formları için)
        List<User> users = jdbcTemplate.query(
            "SELECT user_id, ad, soyad FROM [user] ORDER BY ad, soyad",
            (rs, rowNum) -> {
                User userObj = new User();
                userObj.setUserId(rs.getInt("user_id"));
                userObj.setAd(rs.getString("ad"));
                userObj.setSoyad(rs.getString("soyad"));
                return userObj;
            }
        );
        
        model.addAttribute("users", users);
        
        return "admin";
    }
    
    @PostMapping("/admin/ogrenci/ekle")
    public String ogrenciEkle(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        try {
            // TC Kimlik numarasını byte[] formatına dönüştür
            byte[] encryptedTCNo = null;
            if (user.getTcNo() != null && !user.getTcNo().isEmpty()) {
                encryptedTCNo = user.getTcNo().getBytes();
            }
            
            // Yeni öğrenci kaydı oluştur
            jdbcTemplate.update(
                "INSERT INTO [user] (ad, soyad, email, sifre, rol_id, kayit_tarihi, EncryptedTCNo) VALUES (?, ?, ?, ?, ?, ?, ?)",
                user.getAd(),
                user.getSoyad(),
                user.getEmail(),
                user.getSifre(), // Şifre doğrudan kullanılıyor (geliştirme aşamasında)
                2, // Öğrenci rol_id = 2
                LocalDateTime.now(),
                encryptedTCNo
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Öğrenci başarıyla eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Öğrenci eklenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @PostMapping("/admin/ogrenci/guncelle")
    public String ogrenciGuncelle(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        try {
            // TC Kimlik numarasını byte[] formatına dönüştür
            byte[] encryptedTCNo = null;
            if (user.getTcNo() != null && !user.getTcNo().isEmpty()) {
                encryptedTCNo = user.getTcNo().getBytes();
            }
            
            // Öğrenci bilgilerini güncelle
            jdbcTemplate.update(
                "UPDATE [user] SET ad = ?, soyad = ?, email = ?, EncryptedTCNo = ? WHERE user_id = ?",
                user.getAd(),
                user.getSoyad(),
                user.getEmail(),
                encryptedTCNo,
                user.getUserId()
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Öğrenci bilgileri başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Öğrenci güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @GetMapping("/admin/ogrenci/sil/{id}")
    public String ogrenciSil(@PathVariable("id") Integer userId, RedirectAttributes redirectAttributes) {
        try {
            // Öğrenciyi sil
            jdbcTemplate.update("DELETE FROM [user] WHERE user_id = ?", userId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Öğrenci başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Öğrenci silinirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    // Eğitmen Yönetimi İşlemleri
    
    @PostMapping("/admin/egitmen/ekle")
    public String egitmenEkle(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        try {
            // TC Kimlik numarasını byte[] formatına dönüştür
            byte[] encryptedTCNo = null;
            if (user.getTcNo() != null && !user.getTcNo().isEmpty()) {
                encryptedTCNo = user.getTcNo().getBytes();
            }
            
            // Yeni eğitmen kaydı oluştur
            jdbcTemplate.update(
                "INSERT INTO [user] (ad, soyad, email, sifre, rol_id, kayit_tarihi, EncryptedTCNo) VALUES (?, ?, ?, ?, ?, ?, ?)",
                user.getAd(),
                user.getSoyad(),
                user.getEmail(),
                user.getSifre(), // Şifre doğrudan kullanılıyor
                3, // Eğitmen rol_id = 3
                LocalDateTime.now(),
                encryptedTCNo
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Eğitmen başarıyla eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Eğitmen eklenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @PostMapping("/admin/egitmen/guncelle")
    public String egitmenGuncelle(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        try {
            // TC Kimlik numarasını byte[] formatına dönüştür
            byte[] encryptedTCNo = null;
            if (user.getTcNo() != null && !user.getTcNo().isEmpty()) {
                encryptedTCNo = user.getTcNo().getBytes();
            }
            
            // Eğitmen bilgilerini güncelle
            jdbcTemplate.update(
                "UPDATE [user] SET ad = ?, soyad = ?, email = ?, EncryptedTCNo = ? WHERE user_id = ?",
                user.getAd(),
                user.getSoyad(),
                user.getEmail(),
                encryptedTCNo,
                user.getUserId()
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Eğitmen bilgileri başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Eğitmen güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @GetMapping("/admin/egitmen/sil/{id}")
    public String egitmenSil(@PathVariable("id") Integer userId, RedirectAttributes redirectAttributes) {
        try {
            // Eğitmeni sil
            jdbcTemplate.update("DELETE FROM [user] WHERE user_id = ?", userId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Eğitmen başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Eğitmen silinirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    // Kategori Yönetimi İşlemleri
    
    @PostMapping("/admin/kategori/ekle")
    public String kategoriEkle(@ModelAttribute Kategori kategori, RedirectAttributes redirectAttributes) {
        try {
            // Yeni kategori kaydı oluştur
            jdbcTemplate.update(
                "INSERT INTO kategori (kategori_adi) VALUES (?)",
                kategori.getKategoriAdi()
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Kategori başarıyla eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Kategori eklenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @PostMapping("/admin/kategori/guncelle")
    public String kategoriGuncelle(@ModelAttribute Kategori kategori, RedirectAttributes redirectAttributes) {
        try {
            // Kategori bilgilerini güncelle
            jdbcTemplate.update(
                "UPDATE kategori SET kategori_adi = ? WHERE kategori_id = ?",
                kategori.getKategoriAdi(),
                kategori.getKategoriId()
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Kategori bilgileri başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Kategori güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @GetMapping("/admin/kategori/sil/{id}")
    public String kategoriSil(@PathVariable("id") Integer kategoriId, RedirectAttributes redirectAttributes) {
        try {
            // İlk önce kategoriye bağlı dersleri kontrol et
            int dersCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ders WHERE kategori_id = ?", 
                Integer.class, 
                kategoriId
            );
            
            if (dersCount > 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu kategoriye bağlı dersler bulunduğu için silinemez. Önce dersleri başka bir kategoriye taşıyın veya silin.");
                return "redirect:/admin";
            }
            
            // Kategoriyi sil
            jdbcTemplate.update("DELETE FROM kategori WHERE kategori_id = ?", kategoriId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Kategori başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Kategori silinirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    // Ders Yönetimi İşlemleri
    
    @PostMapping("/admin/ders/ekle")
    public String dersEkle(@ModelAttribute Ders ders, @RequestParam("kategoriId") Integer kategoriId, 
                          @RequestParam("userId") Integer userId, RedirectAttributes redirectAttributes) {
        try {
            // Yeni ders kaydı oluştur
            jdbcTemplate.update(
                "INSERT INTO ders (ders_adi, kategori_id, user_id) VALUES (?, ?, ?)",
                ders.getDersAdi(),
                kategoriId,
                userId
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Ders başarıyla eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ders eklenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @PostMapping("/admin/ders/guncelle")
    public String dersGuncelle(@ModelAttribute Ders ders, @RequestParam("kategoriId") Integer kategoriId, 
                              @RequestParam("userId") Integer userId, RedirectAttributes redirectAttributes) {
        try {
            // Ders bilgilerini güncelle
            jdbcTemplate.update(
                "UPDATE ders SET ders_adi = ?, kategori_id = ?, user_id = ? WHERE ders_id = ?",
                ders.getDersAdi(),
                kategoriId,
                userId,
                ders.getDersId()
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Ders bilgileri başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ders güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @GetMapping("/admin/ders/sil/{id}")
    public String dersSil(@PathVariable("id") Integer dersId, RedirectAttributes redirectAttributes) {
        try {
            // İlk önce derse bağlı modülleri kontrol et
            int modulCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM modul WHERE ders_id = ?", 
                Integer.class, 
                dersId
            );
            
            if (modulCount > 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse bağlı modüller bulunduğu için silinemez. Önce modülleri silin.");
                return "redirect:/admin";
            }
            
            // Dersi sil
            jdbcTemplate.update("DELETE FROM ders WHERE ders_id = ?", dersId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Ders başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ders silinirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    // Modül Yönetimi İşlemleri
    
    @GetMapping("/admin/moduller/ders/{id}")
    @ResponseBody
    public String getModullerByDers(@PathVariable("id") Integer dersId) {
        try {
            // Belirli bir derse ait modülleri getir
            List<Modul> dersModulleri = jdbcTemplate.query(
                "SELECT modul_id, modul_adi, ders_id FROM modul WHERE ders_id = ? ORDER BY modul_id",
                (ps) -> ps.setInt(1, dersId),
                (rs, rowNum) -> {
                    Modul modul = new Modul();
                    modul.setModulId(rs.getInt("modul_id"));
                    modul.setModulAdi(rs.getString("modul_adi"));
                    
                    Ders ders = new Ders();
                    ders.setDersId(rs.getInt("ders_id"));
                    modul.setDers(ders);
                    
                    return modul;
                }
            );
            
            // HTML tablosu oluştur
            StringBuilder html = new StringBuilder();
            
            if (dersModulleri.isEmpty()) {
                html.append("<tr><td colspan='4'>Bu derse ait kayıtlı modül bulunamadı.</td></tr>");
            } else {
                for (Modul modul : dersModulleri) {
                    html.append("<tr>");
                    html.append("<td>").append(modul.getModulId()).append("</td>");
                    html.append("<td>").append(modul.getModulAdi()).append("</td>");
                    html.append("<td>").append("Ders ").append(modul.getDers().getDersId()).append("</td>");
                    html.append("<td class='action-buttons'>");
                    html.append("<button class='edit-modul-button edit-button' data-id='").append(modul.getModulId())
                        .append("' data-ad='").append(modul.getModulAdi())
                        .append("' data-ders-id='").append(modul.getDers().getDersId()).append("'>Düzenle</button>");
                    html.append("<button class='delete-modul-button delete-button' data-id='").append(modul.getModulId()).append("'>Sil</button>");
                    html.append("</td>");
                    html.append("</tr>");
                }
            }
            
            return html.toString();
        } catch (Exception e) {
            return "<tr><td colspan='4'>Modüller yüklenirken bir hata oluştu: " + e.getMessage() + "</td></tr>";
        }
    }
    
    @GetMapping("/admin/moduller/ders/select/{id}")
    @ResponseBody
    public String getModullerSelectByDers(@PathVariable("id") Integer dersId) {
        try {
            // Belirli bir derse ait modülleri getir
            List<Modul> dersModulleri = jdbcTemplate.query(
                "SELECT modul_id, modul_adi FROM modul WHERE ders_id = ? ORDER BY modul_id",
                (ps) -> ps.setInt(1, dersId),
                (rs, rowNum) -> {
                    Modul modul = new Modul();
                    modul.setModulId(rs.getInt("modul_id"));
                    modul.setModulAdi(rs.getString("modul_adi"));
                    return modul;
                }
            );
            
            // Select options oluştur
            StringBuilder html = new StringBuilder();
            html.append("<option value=\"\">Modül Seçiniz</option>");
            
            for (Modul modul : dersModulleri) {
                html.append("<option value=\"").append(modul.getModulId()).append("\">");
                html.append(modul.getModulAdi()).append("</option>");
            }
            
            return html.toString();
        } catch (Exception e) {
            return "<option value=\"\">Hata: " + e.getMessage() + "</option>";
        }
    }
    
    @PostMapping("/admin/modul/ekle")
    public String modulEkle(@ModelAttribute Modul modul, @RequestParam("dersId") Integer dersId, 
                           RedirectAttributes redirectAttributes) {
        try {
            // Yeni modül kaydı oluştur
            jdbcTemplate.update(
                "INSERT INTO modul (modul_adi, ders_id) VALUES (?, ?)",
                modul.getModulAdi(),
                dersId
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Modül başarıyla eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Modül eklenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @PostMapping("/admin/modul/guncelle")
    public String modulGuncelle(@ModelAttribute Modul modul, @RequestParam("dersId") Integer dersId, 
                               RedirectAttributes redirectAttributes) {
        try {
            // Modül bilgilerini güncelle
            jdbcTemplate.update(
                "UPDATE modul SET modul_adi = ?, ders_id = ? WHERE modul_id = ?",
                modul.getModulAdi(),
                dersId,
                modul.getModulId()
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Modül bilgileri başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Modül güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @GetMapping("/admin/modul/sil/{id}")
    public String modulSil(@PathVariable("id") Integer modulId, RedirectAttributes redirectAttributes) {
        try {
            // İlk önce modüle bağlı videoları kontrol et
            int videoCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM video WHERE modul_id = ?", 
                Integer.class, 
                modulId
            );
            
            if (videoCount > 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu modüle bağlı videolar bulunduğu için silinemez. Önce videoları silin.");
                return "redirect:/admin";
            }
            
            // Modülü sil
            jdbcTemplate.update("DELETE FROM modul WHERE modul_id = ?", modulId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Modül başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Modül silinirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    // Video Yönetimi İşlemleri
    
    @GetMapping("/admin/videolar/modul/{id}")
    @ResponseBody
    public String getVideolarByModul(@PathVariable("id") Integer modulId) {
        try {
            // Belirli bir modüle ait videoları getir
            List<Video> modulVideolari = jdbcTemplate.query(
                "SELECT v.video_id, v.video_adi, v.video_url, v.modul_id, v.ders_id, " +
                "m.modul_adi, d.ders_adi " +
                "FROM video v " +
                "JOIN modul m ON v.modul_id = m.modul_id " +
                "JOIN ders d ON v.ders_id = d.ders_id " +
                "WHERE v.modul_id = ? " +
                "ORDER BY v.video_id DESC",
                (ps) -> ps.setInt(1, modulId),
                (rs, rowNum) -> {
                    Video video = new Video();
                    video.setVideoId(rs.getInt("video_id"));
                    video.setVideoAdi(rs.getString("video_adi"));
                    video.setVideoUrl(rs.getString("video_url"));
                    
                    Modul modul = new Modul();
                    modul.setModulId(rs.getInt("modul_id"));
                    modul.setModulAdi(rs.getString("modul_adi"));
                    video.setModul(modul);
                    
                    Ders ders = new Ders();
                    ders.setDersId(rs.getInt("ders_id"));
                    ders.setDersAdi(rs.getString("ders_adi"));
                    video.setDers(ders);
                    
                    return video;
                }
            );
            
            // HTML tablosu oluştur
            StringBuilder html = new StringBuilder();
            
            if (modulVideolari.isEmpty()) {
                html.append("<tr><td colspan='6'>Bu modüle ait kayıtlı video bulunamadı.</td></tr>");
            } else {
                for (Video video : modulVideolari) {
                    html.append("<tr>");
                    html.append("<td>").append(video.getVideoId()).append("</td>");
                    html.append("<td>").append(video.getVideoAdi()).append("</td>");
                    html.append("<td><a href='").append(video.getVideoUrl()).append("' target='_blank'>").append(video.getVideoUrl()).append("</a></td>");
                    html.append("<td>").append(video.getModul().getModulAdi()).append("</td>");
                    html.append("<td>").append(video.getDers().getDersAdi()).append("</td>");
                    html.append("<td class='action-buttons'>");
                    html.append("<button class='edit-video-button edit-button' data-id='").append(video.getVideoId())
                        .append("' data-ad='").append(video.getVideoAdi())
                        .append("' data-url='").append(video.getVideoUrl())
                        .append("' data-modul-id='").append(video.getModul().getModulId())
                        .append("' data-ders-id='").append(video.getDers().getDersId()).append("'>Düzenle</button>");
                    html.append("<button class='delete-video-button delete-button' data-id='").append(video.getVideoId()).append("'>Sil</button>");
                    html.append("</td>");
                    html.append("</tr>");
                }
            }
            
            return html.toString();
        } catch (Exception e) {
            return "<tr><td colspan='6'>Videolar yüklenirken bir hata oluştu: " + e.getMessage() + "</td></tr>";
        }
    }
    
    @PostMapping("/admin/video/ekle")
    public String videoEkle(@ModelAttribute Video video, @RequestParam("modulId") Integer modulId, 
                           @RequestParam("dersId") Integer dersId, RedirectAttributes redirectAttributes) {
        try {
            // Yeni video kaydı oluştur
            jdbcTemplate.update(
                "INSERT INTO video (video_adi, video_url, modul_id, ders_id) VALUES (?, ?, ?, ?)",
                video.getVideoAdi(),
                video.getVideoUrl(),
                modulId,
                dersId
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Video başarıyla eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Video eklenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @PostMapping("/admin/video/guncelle")
    public String videoGuncelle(@ModelAttribute Video video, @RequestParam("modulId") Integer modulId, 
                               @RequestParam("dersId") Integer dersId, RedirectAttributes redirectAttributes) {
        try {
            // Video bilgilerini güncelle
            jdbcTemplate.update(
                "UPDATE video SET video_adi = ?, video_url = ?, modul_id = ?, ders_id = ? WHERE video_id = ?",
                video.getVideoAdi(),
                video.getVideoUrl(),
                modulId,
                dersId,
                video.getVideoId()
            );
            
            redirectAttributes.addFlashAttribute("successMessage", "Video bilgileri başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Video güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @GetMapping("/admin/video/sil/{id}")
    public String videoSil(@PathVariable("id") Integer videoId, RedirectAttributes redirectAttributes) {
        try {
            // Videoyu sil
            jdbcTemplate.update("DELETE FROM video WHERE video_id = ?", videoId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Video başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Video silinirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    // Log Yönetimi İşlemleri
    
    @PostMapping("/admin/log/ekle")
    public String logEkle(@ModelAttribute LogKayitlari log, @RequestParam(value = "userId", required = false) Integer userId, 
                         RedirectAttributes redirectAttributes) {
        try {
            // Kullanıcı ID kontrolü
            Object[] params;
            String sql;
            
            if (userId != null && userId > 0) {
                sql = "INSERT INTO log_kayitlari (tablo_adi, islem_turu, aciklama, user_id, tarih) VALUES (?, ?, ?, ?, ?)"; 
                params = new Object[] {log.getTabloAdi(), log.getIslemTuru(), log.getAciklama(), userId, LocalDateTime.now()};
            } else {
                sql = "INSERT INTO log_kayitlari (tablo_adi, islem_turu, aciklama, tarih) VALUES (?, ?, ?, ?)"; 
                params = new Object[] {log.getTabloAdi(), log.getIslemTuru(), log.getAciklama(), LocalDateTime.now()};
            }
            
            // Yeni log kaydı oluştur
            jdbcTemplate.update(sql, params);
            
            redirectAttributes.addFlashAttribute("successMessage", "Log kaydı başarıyla eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Log kaydı eklenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @PostMapping("/admin/log/guncelle")
    public String logGuncelle(@ModelAttribute LogKayitlari log, @RequestParam(value = "userId", required = false) Integer userId, 
                             RedirectAttributes redirectAttributes) {
        try {
            // Kullanıcı ID kontrolü
            Object[] params;
            String sql;
            
            if (userId != null && userId > 0) {
                sql = "UPDATE log_kayitlari SET tablo_adi = ?, islem_turu = ?, aciklama = ?, user_id = ? WHERE log_id = ?"; 
                params = new Object[] {log.getTabloAdi(), log.getIslemTuru(), log.getAciklama(), userId, log.getLogId()};
            } else {
                sql = "UPDATE log_kayitlari SET tablo_adi = ?, islem_turu = ?, aciklama = ?, user_id = NULL WHERE log_id = ?"; 
                params = new Object[] {log.getTabloAdi(), log.getIslemTuru(), log.getAciklama(), log.getLogId()};
            }
            
            // Log bilgilerini güncelle
            jdbcTemplate.update(sql, params);
            
            redirectAttributes.addFlashAttribute("successMessage", "Log kaydı başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Log kaydı güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
    
    @GetMapping("/admin/log/sil/{id}")
    public String logSil(@PathVariable("id") Integer logId, RedirectAttributes redirectAttributes) {
        try {
            // Log kaydını sil
            jdbcTemplate.update("DELETE FROM log_kayitlari WHERE log_id = ?", logId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Log kaydı başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Log kaydı silinirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/admin";
    }
}
