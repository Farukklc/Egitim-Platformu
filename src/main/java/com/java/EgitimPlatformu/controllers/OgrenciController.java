package com.java.EgitimPlatformu.controllers;

import com.java.EgitimPlatformu.models.Ders;
import com.java.EgitimPlatformu.models.Kategori;
// Şu anda entity sınıflarını doğrudan kullanmıyoruz, SQL sorguları ile çalışıyoruz
import com.java.EgitimPlatformu.models.Rol;
import com.java.EgitimPlatformu.models.User;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import java.util.ArrayList;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class OgrenciController {

    @Autowired
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public OgrenciController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    
    @PostMapping("/ogrenci/yorum-ekle")
    public ResponseEntity<Map<String, Object>> yorumEkle(
            @RequestParam("dersId") Integer dersId,
            @RequestParam("yorumMetni") String yorumMetni,
            HttpSession session) {
        
        Map<String, Object> response = new HashMap<>();
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            response.put("success", false);
            response.put("message", "Bu işlem için yetkiniz yok!");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        
        try {
            // Kullanıcının bu dersi satın alıp almadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odeme WHERE user_id = ? AND ders_id = ?";
            int count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, userId, dersId);
            
            if (count == 0) {
                response.put("success", false);
                response.put("message", "Bu derse yorum yapma yetkiniz yok!");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }
            
            // Yorumu ekle
            String insertSql = "INSERT INTO yorum (user_id, ders_id, yorum_metni, tarih) VALUES (?, ?, ?, ?)";
            jdbcTemplate.update(insertSql, userId, dersId, yorumMetni, LocalDateTime.now());
            
            // Kullanıcı bilgilerini getir
            String userSql = "SELECT ad, soyad FROM [user] WHERE user_id = ?";
            Map<String, Object> user = jdbcTemplate.queryForMap(userSql, userId);
            
            response.put("success", true);
            response.put("message", "Yorumunuz başarıyla eklendi.");
            response.put("yorumBilgisi", Map.of(
                "kullaniciAdi", user.get("ad") + " " + user.get("soyad"),
                "yorumMetni", yorumMetni,
                "tarih", LocalDateTime.now().toString()
            ));
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Yorum eklenirken bir hata oluştu: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
    
    @GetMapping("/ogrenci/yorumlar/{dersId}")
    public ResponseEntity<List<Map<String, Object>>> dersYorumlari(@PathVariable("dersId") Integer dersId, HttpSession session) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(List.of());
        }
        
        try {
            // Kullanıcının bu dersi satın alıp almadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odeme WHERE user_id = ? AND ders_id = ?";
            int count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, userId, dersId);
            
            if (count == 0) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(List.of());
            }
            
            // Yorumları getir
            String yorumlarSql = 
                "SELECT y.yorum_id, y.yorum_metni, y.tarih, u.ad, u.soyad " +
                "FROM yorum y " +
                "JOIN [user] u ON y.user_id = u.user_id " +
                "WHERE y.ders_id = ? " +
                "ORDER BY y.tarih DESC";
            
            List<Map<String, Object>> yorumlar = jdbcTemplate.query(
                yorumlarSql, 
                (rs, rowNum) -> {
                    Map<String, Object> yorum = new HashMap<>();
                    yorum.put("yorumId", rs.getInt("yorum_id"));
                    yorum.put("yorumMetni", rs.getString("yorum_metni"));
                    yorum.put("tarih", rs.getTimestamp("tarih").toLocalDateTime().toString());
                    yorum.put("kullaniciAdi", rs.getString("ad") + " " + rs.getString("soyad"));
                    return yorum;
                },
                dersId
            );
            
            return ResponseEntity.ok(yorumlar);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(List.of());
        }
    }
    
    @GetMapping("/ogrenci/profil")
    public String profil(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }
        
        // Kullanıcı bilgilerini getir
        String userSql = "SELECT * FROM [user] WHERE user_id = ?";
        User user = jdbcTemplate.queryForObject(userSql, new Object[]{userId}, new RowMapper<User>() {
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
        model.addAttribute("activeTab", "profil");
        
        return "ogrenci";
    }
    
    @PostMapping("/ogrenci/profil-guncelle")
    public String profilGuncelle(
            @RequestParam("ad") String ad,
            @RequestParam("soyad") String soyad,
            @RequestParam("email") String email,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }
        
        try {
            // Profil bilgilerini güncelle
            String updateSql = "UPDATE [user] SET ad = ?, soyad = ?, email = ? WHERE user_id = ?";
            jdbcTemplate.update(updateSql, ad, soyad, email, userId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Profil bilgileriniz başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Profil güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/ogrenci/profil";
    }
    
    @PostMapping("/ogrenci/sifre-guncelle")
    public String sifreGuncelle(
            @RequestParam("mevcutSifre") String mevcutSifre,
            @RequestParam("yeniSifre") String yeniSifre,
            @RequestParam("yeniSifreTekrar") String yeniSifreTekrar,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }
        
        // Yeni şifre ve tekrarı eşleşiyor mu kontrol et
        if (!yeniSifre.equals(yeniSifreTekrar)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Yeni şifre ve tekrarı eşleşmiyor.");
            return "redirect:/ogrenci/profil";
        }
        
        try {
            // Mevcut şifreyi kontrol et
            String checkSql = "SELECT COUNT(*) FROM [user] WHERE user_id = ? AND sifre = ?";
            int count = jdbcTemplate.queryForObject(checkSql, Integer.class, userId, mevcutSifre);
            
            if (count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Mevcut şifreniz yanlış.");
                return "redirect:/ogrenci/profil";
            }
            
            // Şifreyi güncelle
            String updateSql = "UPDATE [user] SET sifre = ? WHERE user_id = ?";
            jdbcTemplate.update(updateSql, yeniSifre, userId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Şifreniz başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Şifre güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/ogrenci/profil";
    }

    @GetMapping("/ogrenci")
    public String ogrenciPanel(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }
        
        // Kullanıcı bilgilerini getir
        String userSql = "SELECT * FROM [user] WHERE user_id = ?";
        User user = jdbcTemplate.queryForObject(userSql, new Object[]{userId}, new RowMapper<User>() {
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
        
        // Kategorileri getir
        String kategoriSql = "SELECT * FROM kategori ORDER BY kategori_adi";
        List<Kategori> kategoriler = jdbcTemplate.query(kategoriSql, new RowMapper<Kategori>() {
            @Override
            public Kategori mapRow(ResultSet rs, int rowNum) throws SQLException {
                Kategori kategori = new Kategori();
                kategori.setKategoriId(rs.getInt("kategori_id"));
                kategori.setKategoriAdi(rs.getString("kategori_adi"));
                return kategori;
            }
        });
        
        // Satın alınan dersleri getir
        String satinAlinanDerslerSql = 
            "SELECT d.ders_id, d.ders_adi, k.kategori_id, k.kategori_adi, u.user_id, u.ad, u.soyad " +
            "FROM odeme o " +
            "JOIN ders d ON o.ders_id = d.ders_id " +
            "JOIN kategori k ON d.kategori_id = k.kategori_id " +
            "JOIN [user] u ON d.user_id = u.user_id " +
            "WHERE o.user_id = ?";
        
        List<Ders> satinAlinanDersler = jdbcTemplate.query(satinAlinanDerslerSql, new Object[]{userId}, new RowMapper<Ders>() {
            @Override
            public Ders mapRow(ResultSet rs, int rowNum) throws SQLException {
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
        });
        
        model.addAttribute("user", user);
        model.addAttribute("kategoriler", kategoriler);
        model.addAttribute("satinAlinanDersler", satinAlinanDersler);
        model.addAttribute("activeTab", "anasayfa");
        
        return "ogrenci";
    }
    
    @GetMapping("/ogrenci/derslerim")
    public String derslerim(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }
        
        // Kullanıcı bilgilerini getir
        String userSql = "SELECT * FROM [user] WHERE user_id = ?";
        User user = jdbcTemplate.queryForObject(userSql, new Object[]{userId}, new RowMapper<User>() {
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
        
        // Satın alınan dersleri getir
        String satinAlinanDerslerSql = 
            "SELECT d.ders_id, d.ders_adi, k.kategori_id, k.kategori_adi, u.user_id, u.ad, u.soyad " +
            "FROM odeme o " +
            "JOIN ders d ON o.ders_id = d.ders_id " +
            "JOIN kategori k ON d.kategori_id = k.kategori_id " +
            "JOIN [user] u ON d.user_id = u.user_id " +
            "WHERE o.user_id = ?";
        
        List<Ders> satinAlinanDersler = jdbcTemplate.query(satinAlinanDerslerSql, new Object[]{userId}, new RowMapper<Ders>() {
            @Override
            public Ders mapRow(ResultSet rs, int rowNum) throws SQLException {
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
        });
        
        model.addAttribute("user", user);
        model.addAttribute("satinAlinanDersler", satinAlinanDersler);
        model.addAttribute("activeTab", "derslerim");
        
        return "ogrenci";
    }
    
    @GetMapping("/sinavlarim")
    public String sinavlarim(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }
        
        // Kullanıcı bilgilerini getir
        String userSql = "SELECT * FROM [user] WHERE user_id = ?";
        User user = jdbcTemplate.queryForObject(userSql, new Object[]{userId}, new RowMapper<User>() {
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
        
        // Satın alınan derslerin sınavlarını getir
        String sinavlarSql = 
            "SELECT s.sinav_id, d.ders_adi " +
            "FROM sinav s " +
            "JOIN ders d ON s.ders_id = d.ders_id " +
            "JOIN odeme o ON d.ders_id = o.ders_id " +
            "WHERE o.user_id = ? " +
            "ORDER BY d.ders_adi";
        
        List<Map<String, Object>> sinavlar = jdbcTemplate.queryForList(sinavlarSql, userId);
        
        model.addAttribute("user", user);
        model.addAttribute("sinavlar", sinavlar);
        model.addAttribute("activeTab", "sinavlarim");
        
        return "ogrenci";
    }
    
    @GetMapping("/ogrenci/ders/{dersId}/moduller")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getDersModuller(@PathVariable Integer dersId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            response.put("success", false);
            response.put("message", "Oturum hatası! Lütfen tekrar giriş yapın.");
            return ResponseEntity.ok(response);
        }
        
        try {
            // Kullanıcının dersi satın alıp almadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odeme WHERE user_id = ? AND ders_id = ?";
            Integer satinAlinmisMi = jdbcTemplate.queryForObject(kontrolSql, Integer.class, userId, dersId);
            
            if (satinAlinmisMi == 0) {
                response.put("success", false);
                response.put("message", "Bu derse erişim yetkiniz yok! Lütfen önce dersi satın alın.");
                return ResponseEntity.ok(response);
            }
            
            // Ders bilgilerini getir
            String dersSql = "SELECT d.*, k.kategori_adi, u.ad, u.soyad FROM ders d " +
                             "JOIN kategori k ON d.kategori_id = k.kategori_id " +
                             "JOIN [user] u ON d.user_id = u.user_id " +
                             "WHERE d.ders_id = ?";
            Map<String, Object> ders = jdbcTemplate.queryForMap(dersSql, dersId);
            
            // Modül bilgilerini getir
            String modulSql = "SELECT * FROM modul WHERE ders_id = ? ORDER BY modul_id";
            List<Map<String, Object>> moduller = jdbcTemplate.queryForList(modulSql, dersId);
            
            // Her modül için videoları getir
            for (Map<String, Object> modul : moduller) {
                Integer modulId = (Integer) modul.get("modul_id");
                String videoSql = "SELECT * FROM video WHERE modul_id = ? ORDER BY video_id";
                List<Map<String, Object>> videolar = jdbcTemplate.queryForList(videoSql, modulId);
                modul.put("videolar", videolar);
                
                // Modüle ait testleri getir
                String testSql = "SELECT * FROM test WHERE modul_id = ? ORDER BY test_id";
                List<Map<String, Object>> testler = jdbcTemplate.queryForList(testSql, modulId);
                modul.put("testler", testler);
            }
            
            response.put("success", true);
            response.put("ders", ders);
            response.put("moduller", moduller);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Modüller yüklenirken bir hata oluştu: " + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }
    
    @GetMapping("/ogrenci/video/{videoId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getVideoIcerik(@PathVariable Integer videoId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            response.put("success", false);
            response.put("message", "Oturum hatası! Lütfen tekrar giriş yapın.");
            return ResponseEntity.ok(response);
        }
        
        try {
            // Video bilgilerini getir
            String videoSql = "SELECT v.*, m.modul_adi, d.ders_id FROM video v " +
                               "JOIN modul m ON v.modul_id = m.modul_id " +
                               "JOIN ders d ON m.ders_id = d.ders_id " +
                               "WHERE v.video_id = ?";
            Map<String, Object> video = jdbcTemplate.queryForMap(videoSql, videoId);
            
            Integer dersId = (Integer) video.get("ders_id");
            
            // Kullanıcının dersi satın alıp almadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odeme WHERE user_id = ? AND ders_id = ?";
            Integer satinAlinmisMi = jdbcTemplate.queryForObject(kontrolSql, Integer.class, userId, dersId);
            
            if (satinAlinmisMi == 0) {
                response.put("success", false);
                response.put("message", "Bu içeriğe erişim yetkiniz yok!");
                return ResponseEntity.ok(response);
            }
            
            // Önceki videoların izlenme durumunu kontrol et - bu kısım frontend'de localStorage ile yönetilecek
            boolean oncekiVideoIzlenmis = true; // Varsayılan olarak true, frontend'de kontrol edilecek
            
            // Eğer bu modüldeki ilk video değilse, önceki videoların listesini gönder
            Integer modulId = (Integer) video.get("modul_id");
            String oncekiVideoSql = "SELECT v.video_id FROM video v WHERE v.modul_id = ? AND v.video_id < ? ORDER BY v.video_id";
            List<Map<String, Object>> oncekiVideolar = jdbcTemplate.queryForList(oncekiVideoSql, modulId, videoId);
            
            // Önceki videoların ID'lerini bir listeye ekle
            List<Integer> oncekiVideoIdleri = new ArrayList<>();
            for (Map<String, Object> oncekiVideo : oncekiVideolar) {
                oncekiVideoIdleri.add((Integer) oncekiVideo.get("video_id"));
            }
            
            response.put("success", true);
            response.put("videoBaslik", video.get("video_adi"));
            response.put("videoAciklama", video.get("modul_adi") + " - Video");
            response.put("videoUrl", video.get("video_url"));
            response.put("izlenmisMi", false); // Frontend'de localStorage ile kontrol edilecek
            response.put("oncekiVideoIzlenmis", oncekiVideoIzlenmis);
            response.put("videoId", videoId);
            response.put("oncekiVideoIdleri", oncekiVideoIdleri);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Video yüklenirken bir hata oluştu: " + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }
    
    @GetMapping("/ogrenci/video/{videoId}/soru")
    public ResponseEntity<Map<String, Object>> getVideoSoru(@PathVariable Integer videoId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        System.out.println("getVideoSoru metodu çağrıldı, videoId: " + videoId);
        
        // Kullanıcı oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            System.out.println("Kullanıcı oturum kontrolü başarısız!");
            response.put("success", false);
            response.put("message", "Bu işlem için yetkiniz yok!");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }
        
        try {
            // Video bilgilerini getir
            String videoSql = "SELECT v.*, m.modul_id FROM video v " +
                             "JOIN modul m ON v.modul_id = m.modul_id " +
                             "WHERE v.video_id = ?";
            
            Map<String, Object> video = jdbcTemplate.queryForMap(videoSql, videoId);
            Integer modulId = (Integer) video.get("modul_id");
            Integer dersId = (Integer) video.get("ders_id");
            
            // Kullanıcının bu dersi satın alıp almadığını kontrol et
            String odemeSql = "SELECT COUNT(*) FROM odeme WHERE user_id = ? AND ders_id = ? AND durum = 1";
            Integer odemeVarMi = jdbcTemplate.queryForObject(odemeSql, Integer.class, userId, dersId);
            
            if (odemeVarMi == null || odemeVarMi == 0) {
                response.put("success", false);
                response.put("message", "Bu içeriğe erişmek için dersi satın almanız gerekiyor!");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }
            
            // Soru bilgilerini getir
            String soruSql = "SELECT * FROM soru WHERE video_id = ? AND modul_id = ?";
            Map<String, Object> soru;
            
            try {
                soru = jdbcTemplate.queryForMap(soruSql, videoId, modulId);
            } catch (EmptyResultDataAccessException e) {
                response.put("success", false);
                response.put("message", "Bu video için soru bulunamadı!");
                return ResponseEntity.ok(response);
            }
            
            response.put("success", true);
            response.put("soruId", soru.get("soru_id"));
            response.put("soruIcerik", soru.get("icerik"));
            response.put("secenekA", soru.get("secenek_a"));
            response.put("secenekB", soru.get("secenek_b"));
            response.put("secenekC", soru.get("secenek_c"));
            response.put("secenekD", soru.get("secenek_d"));
            // Doğru cevabı client'a göndermiyoruz, güvenlik için
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Soru bilgileri getirilirken bir hata oluştu: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
    
    @GetMapping("/ogrenci/soru/{soruId}")
    public ResponseEntity<Map<String, Object>> getSoruBilgileriById(@PathVariable Integer soruId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        System.out.println("getSoruById metodu çağrıldı, soruId: " + soruId);
        
        // Kullanıcı oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            System.out.println("Kullanıcı oturum kontrolü başarısız!");
            response.put("success", false);
            response.put("message", "Bu işlem için yetkiniz yok!");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }
        
        try {
            // Doğrudan soru ID'ye göre soru bilgilerini getir
            String soruSql = "SELECT * FROM soru WHERE soru_id = ?";
            System.out.println("Soru sorgusu: " + soruSql);
            System.out.println("Sorgu parametresi: soruId = " + soruId);
            
            Map<String, Object> soru;
            
            try {
                soru = jdbcTemplate.queryForMap(soruSql, soruId);
                System.out.println("Sorgu başarılı, sonuç: " + soru);
            } catch (EmptyResultDataAccessException e) {
                System.out.println("Sorgu sonuç bulunamadı: " + e.getMessage());
                response.put("success", false);
                response.put("message", "Bu ID için soru bulunamadı!");
                return ResponseEntity.ok(response);
            }
            
            Integer modulId = (Integer) soru.get("modul_id");
            Integer videoId = (Integer) soru.get("video_id");
            
            // Video bilgilerini getir
            String videoSql = "SELECT v.*, m.modul_id, d.ders_id FROM video v " +
                             "JOIN modul m ON v.modul_id = m.modul_id " +
                             "JOIN ders d ON m.ders_id = d.ders_id " +
                             "WHERE v.video_id = ?";
            
            Map<String, Object> video;
            try {
                video = jdbcTemplate.queryForMap(videoSql, videoId);
            } catch (EmptyResultDataAccessException e) {
                response.put("success", false);
                response.put("message", "Bu soru için video bulunamadı!");
                return ResponseEntity.ok(response);
            }
            
            Integer dersId = (Integer) video.get("ders_id");
            
            // Ödeme kontrolünü kaldırıyoruz - Video quiz soruları için ödeme kontrolüne gerek yok
            System.out.println("Soru gösterme işleminde ödeme kontrolü kaldırıldı. Ders ID: " + dersId);
            
            // Yanıtı oluştur
            response.put("success", true);
            response.put("soruId", soru.get("soru_id"));
            response.put("soruIcerik", soru.get("icerik"));
            response.put("secenekA", soru.get("secenek_a"));
            response.put("secenekB", soru.get("secenek_b"));
            response.put("secenekC", soru.get("secenek_c"));
            response.put("secenekD", soru.get("secenek_d"));
            // Doğru cevabı client'a göndermiyoruz, güvenlik için
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.out.println("========== HATA DETAYI ===========");
            System.out.println("Hata sınıfı: " + e.getClass().getName());
            System.out.println("Hata mesajı: " + e.getMessage());
            System.out.println("Hata oluştuğu metod: getSoruBilgileriById");
            System.out.println("Soru ID: " + soruId);
            e.printStackTrace();
            System.out.println("========== HATA SONU ============");
            
            response.put("success", false);
            response.put("message", "Soru bilgileri getirilirken bir hata oluştu: " + e.getMessage());
            response.put("errorType", e.getClass().getSimpleName());
            response.put("errorDetail", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
    
    @PostMapping("/ogrenci/video/{videoId}/cevapla")
    public ResponseEntity<Map<String, Object>> cevapKontrol(@PathVariable Integer videoId, 
                                                        @RequestParam("cevap") String cevap,
                                                        HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        // Kullanıcı oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            response.put("success", false);
            response.put("message", "Oturum açmanız gerekiyor!");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        
        // Kullanıcı rolü kontrolü
        Integer rolId = (Integer) session.getAttribute("userRolId");
        if (rolId != 2) { // Öğrenci rolü kontrolü
            response.put("success", false);
            response.put("message", "Bu işlem için yetkiniz yok!");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }
        
        try {
            // Video bilgilerini getir
            String videoSql = "SELECT v.*, m.modul_id FROM video v " +
                             "JOIN modul m ON v.modul_id = m.modul_id " +
                             "WHERE v.video_id = ?";
            
            Map<String, Object> video = jdbcTemplate.queryForMap(videoSql, videoId);
            Integer modulId = (Integer) video.get("modul_id");
            
            // Soru bilgilerini getir
            String soruSql = "SELECT * FROM soru WHERE video_id = ? AND modul_id = ?";
            Map<String, Object> soru;
            
            try {
                soru = jdbcTemplate.queryForMap(soruSql, videoId, modulId);
            } catch (EmptyResultDataAccessException e) {
                response.put("success", false);
                response.put("message", "Bu video için soru bulunamadı!");
                return ResponseEntity.ok(response);
            }
            
            // Cevap doğru mu kontrol et
            String dogruCevap = (String) soru.get("dogru_cevap");
            String secenekA = (String) soru.get("secenek_a");
            String secenekB = (String) soru.get("secenek_b");
            String secenekC = (String) soru.get("secenek_c");
            String secenekD = (String) soru.get("secenek_d");
            
            System.out.println("Video cevaplama - Doğru cevap metni: " + dogruCevap);
            System.out.println("Video cevaplama - Kullanıcı cevabı: " + cevap);
            System.out.println("Video cevaplama - Seçenek A: " + secenekA);
            System.out.println("Video cevaplama - Seçenek B: " + secenekB);
            System.out.println("Video cevaplama - Seçenek C: " + secenekC);
            System.out.println("Video cevaplama - Seçenek D: " + secenekD);
            
            // Kullanıcının seçtiği seçeneğin doğru cevap olup olmadığını kontrol et
            boolean dogruMu = false;
            
            if ("otomatik".equals(cevap)) {
                dogruMu = true;
            } 
            // Durum 1: Doğru cevap doğrudan seçenek harfi olarak kaydedilmişse (A, B, C, D)
            else if (dogruCevap.equalsIgnoreCase("A") && "A".equalsIgnoreCase(cevap)) {
                dogruMu = true;
            } else if (dogruCevap.equalsIgnoreCase("B") && "B".equalsIgnoreCase(cevap)) {
                dogruMu = true;
            } else if (dogruCevap.equalsIgnoreCase("C") && "C".equalsIgnoreCase(cevap)) {
                dogruMu = true;
            } else if (dogruCevap.equalsIgnoreCase("D") && "D".equalsIgnoreCase(cevap)) {
                dogruMu = true;
            }
            // Durum 2: Doğru cevap seçenek metni olarak kaydedilmişse
            else if ("A".equalsIgnoreCase(cevap) && dogruCevap.equals(secenekA)) {
                dogruMu = true;
            } else if ("B".equalsIgnoreCase(cevap) && dogruCevap.equals(secenekB)) {
                dogruMu = true;
            } else if ("C".equalsIgnoreCase(cevap) && dogruCevap.equals(secenekC)) {
                dogruMu = true;
            } else if ("D".equalsIgnoreCase(cevap) && dogruCevap.equals(secenekD)) {
                dogruMu = true;
            }
            
            System.out.println("Video cevaplama - Cevap doğru mu? " + dogruMu);
            
            if (dogruMu) {
                // Frontend'de localStorage ile izlendi olarak işaretlenecek
                response.put("success", true);
                response.put("dogruCevap", true);
                response.put("message", "Tebrikler! Doğru cevap verdiniz.");
                response.put("videoId", videoId); // Frontend'de localStorage'a kaydedilecek
            } else {
                response.put("success", true);
                response.put("dogruCevap", false);
                response.put("message", "Yanlış cevap! Lütfen tekrar deneyin.");
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Cevap kontrol edilirken bir hata oluştu: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
    
    @PostMapping("/ogrenci/soru/{soruId}/cevapla")
    public ResponseEntity<Map<String, Object>> soruCevapKontrol(@PathVariable Integer soruId, 
                                                         @RequestParam("cevap") String cevap,
                                                         HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        System.out.println("soruCevapKontrol metodu çağrıldı, soruId: " + soruId + ", cevap: " + cevap);
        
        // Kullanıcı oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            System.out.println("Kullanıcı oturum kontrolü başarısız!");
            response.put("success", false);
            response.put("message", "Bu işlem için yetkiniz yok!");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }
        
        try {
            // Doğrudan soru ID'ye göre soru bilgilerini getir
            String soruSql = "SELECT * FROM soru WHERE soru_id = ?";
            System.out.println("Soru sorgusu: " + soruSql);
            System.out.println("Sorgu parametresi: soruId = " + soruId);
            
            Map<String, Object> soru;
            
            try {
                soru = jdbcTemplate.queryForMap(soruSql, soruId);
                System.out.println("Sorgu başarılı, sonuç: " + soru);
            } catch (EmptyResultDataAccessException e) {
                System.out.println("Sorgu sonuç bulunamadı: " + e.getMessage());
                response.put("success", false);
                response.put("message", "Bu ID için soru bulunamadı!");
                return ResponseEntity.ok(response);
            }
            
            Integer videoId = (Integer) soru.get("video_id");
            
            // Video bilgilerini getir
            String videoSql = "SELECT v.*, m.modul_id, d.ders_id FROM video v " +
                             "JOIN modul m ON v.modul_id = m.modul_id " +
                             "JOIN ders d ON m.ders_id = d.ders_id " +
                             "WHERE v.video_id = ?";
            
            Map<String, Object> video;
            try {
                video = jdbcTemplate.queryForMap(videoSql, videoId);
            } catch (EmptyResultDataAccessException e) {
                response.put("success", false);
                response.put("message", "Bu soru için video bulunamadı!");
                return ResponseEntity.ok(response);
            }
            
            Integer dersId = (Integer) video.get("ders_id");
            
            // Ödeme kontrolünü kaldırıyoruz - Video quiz soruları için ödeme kontrolüne gerek yok
            System.out.println("Cevap kontrol işleminde ödeme kontrolü kaldırıldı. Ders ID: " + dersId);
            
            // Cevap doğru mu kontrol et
            String dogruCevap = (String) soru.get("dogru_cevap");
            String secenekA = (String) soru.get("secenek_a");
            String secenekB = (String) soru.get("secenek_b");
            String secenekC = (String) soru.get("secenek_c");
            String secenekD = (String) soru.get("secenek_d");
            
            System.out.println("Doğru cevap metni: " + dogruCevap);
            System.out.println("Kullanıcı cevabı: " + cevap);
            System.out.println("Seçenek A: " + secenekA);
            System.out.println("Seçenek B: " + secenekB);
            System.out.println("Seçenek C: " + secenekC);
            System.out.println("Seçenek D: " + secenekD);
            
            // Kullanıcının seçtiği seçeneğin doğru cevap olup olmadığını kontrol et
            boolean dogruMu = false;
            
            if ("otomatik".equals(cevap)) {
                dogruMu = true;
            } 
            // Durum 1: Doğru cevap doğrudan seçenek harfi olarak kaydedilmişse (A, B, C, D)
            else if (dogruCevap.equalsIgnoreCase("A") && "A".equalsIgnoreCase(cevap)) {
                dogruMu = true;
            } else if (dogruCevap.equalsIgnoreCase("B") && "B".equalsIgnoreCase(cevap)) {
                dogruMu = true;
            } else if (dogruCevap.equalsIgnoreCase("C") && "C".equalsIgnoreCase(cevap)) {
                dogruMu = true;
            } else if (dogruCevap.equalsIgnoreCase("D") && "D".equalsIgnoreCase(cevap)) {
                dogruMu = true;
            }
            // Durum 2: Doğru cevap seçenek metni olarak kaydedilmişse
            else if ("A".equalsIgnoreCase(cevap) && dogruCevap.equals(secenekA)) {
                dogruMu = true;
            } else if ("B".equalsIgnoreCase(cevap) && dogruCevap.equals(secenekB)) {
                dogruMu = true;
            } else if ("C".equalsIgnoreCase(cevap) && dogruCevap.equals(secenekC)) {
                dogruMu = true;
            } else if ("D".equalsIgnoreCase(cevap) && dogruCevap.equals(secenekD)) {
                dogruMu = true;
            }
            
            System.out.println("Cevap doğru mu? " + dogruMu);
            
            if (dogruMu) {
                // Frontend'de localStorage ile izlendi olarak işaretlenecek
                response.put("success", true);
                response.put("dogruCevap", true);
                response.put("message", "Tebrikler! Doğru cevap verdiniz.");
                response.put("videoId", videoId); // Frontend'de localStorage'a kaydedilecek
            } else {
                response.put("success", true);
                response.put("dogruCevap", false);
                response.put("message", "Yanlış cevap! Lütfen tekrar deneyin.");
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.out.println("========== CEVAP KONTROL HATASI ===========");
            System.out.println("Hata sınıfı: " + e.getClass().getName());
            System.out.println("Hata mesajı: " + e.getMessage());
            System.out.println("Hata oluştuğu metod: soruCevapKontrol");
            System.out.println("Soru ID: " + soruId);
            System.out.println("Kullanıcı cevabı: " + cevap);
            e.printStackTrace();
            System.out.println("========== HATA SONU ============");
            
            response.put("success", false);
            response.put("message", "Cevap kontrol edilirken bir hata oluştu: " + e.getMessage());
            response.put("errorType", e.getClass().getSimpleName());
            response.put("errorDetail", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
    
    @GetMapping("/ogrenci/kategori/{kategoriId}")
    public String kategoriDersleri(@PathVariable Integer kategoriId, HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }
        
        // Kullanıcı bilgilerini getir
        String userSql = "SELECT * FROM [user] WHERE user_id = ?";
        User user = jdbcTemplate.queryForObject(userSql, new Object[]{userId}, new RowMapper<User>() {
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
        
        // Kategoriyi getir
        String kategoriSql = "SELECT * FROM kategori WHERE kategori_id = ?";
        Kategori kategori = jdbcTemplate.queryForObject(kategoriSql, new Object[]{kategoriId}, new RowMapper<Kategori>() {
            @Override
            public Kategori mapRow(ResultSet rs, int rowNum) throws SQLException {
                Kategori kategori = new Kategori();
                kategori.setKategoriId(rs.getInt("kategori_id"));
                kategori.setKategoriAdi(rs.getString("kategori_adi"));
                return kategori;
            }
        });
        
        // Kategoriye ait dersleri getir
        String derslerSql = "SELECT d.*, u.ad as egitmen_ad, u.soyad as egitmen_soyad FROM ders d INNER JOIN [user] u ON d.user_id = u.user_id WHERE d.kategori_id = ?";
        List<Ders> dersler = jdbcTemplate.query(derslerSql, new Object[]{kategoriId}, new RowMapper<Ders>() {
            @Override
            public Ders mapRow(ResultSet rs, int rowNum) throws SQLException {
                Ders ders = new Ders();
                ders.setDersId(rs.getInt("ders_id"));
                ders.setDersAdi(rs.getString("ders_adi"));
                
                User egitmen = new User();
                egitmen.setUserId(rs.getInt("user_id"));
                egitmen.setAd(rs.getString("egitmen_ad"));
                egitmen.setSoyad(rs.getString("egitmen_soyad"));
                ders.setUser(egitmen);
                
                return ders;
            }
        });
        
        // Tüm kategorileri getir
        String tumKategoriSql = "SELECT * FROM kategori ORDER BY kategori_adi";
        List<Kategori> kategoriler = jdbcTemplate.query(tumKategoriSql, new RowMapper<Kategori>() {
            @Override
            public Kategori mapRow(ResultSet rs, int rowNum) throws SQLException {
                Kategori kat = new Kategori();
                kat.setKategoriId(rs.getInt("kategori_id"));
                kat.setKategoriAdi(rs.getString("kategori_adi"));
                return kat;
            }
        });
        
        // Satın alınan dersleri getir
        String satinAlinanDerslerSql = 
            "SELECT d.ders_id, d.ders_adi, k.kategori_id, k.kategori_adi, u.user_id, u.ad, u.soyad " +
            "FROM odeme o " +
            "JOIN ders d ON o.ders_id = d.ders_id " +
            "JOIN kategori k ON d.kategori_id = k.kategori_id " +
            "JOIN [user] u ON d.user_id = u.user_id " +
            "WHERE o.user_id = ?";
        
        List<Ders> satinAlinanDersler = jdbcTemplate.query(satinAlinanDerslerSql, new Object[]{userId}, new RowMapper<Ders>() {
            @Override
            public Ders mapRow(ResultSet rs, int rowNum) throws SQLException {
                Ders ders = new Ders();
                ders.setDersId(rs.getInt("ders_id"));
                ders.setDersAdi(rs.getString("ders_adi"));
                
                Kategori kat = new Kategori();
                kat.setKategoriId(rs.getInt("kategori_id"));
                kat.setKategoriAdi(rs.getString("kategori_adi"));
                ders.setKategori(kat);
                
                User egitmen = new User();
                egitmen.setUserId(rs.getInt("user_id"));
                egitmen.setAd(rs.getString("ad"));
                egitmen.setSoyad(rs.getString("soyad"));
                ders.setUser(egitmen);
                
                return ders;
            }
        });
        
        model.addAttribute("user", user);
        model.addAttribute("kategori", kategori);
        model.addAttribute("dersler", dersler);
        model.addAttribute("kategoriler", kategoriler);
        model.addAttribute("satinAlinanDersler", satinAlinanDersler);
        model.addAttribute("activeTab", "anasayfa");
        
        return "ogrenci";
    }
    
    @GetMapping("/ogrenci/test/{testId}/sorular")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTestSorular(@PathVariable Integer testId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            response.put("success", false);
            response.put("message", "Oturum hatası! Lütfen tekrar giriş yapın.");
            return ResponseEntity.ok(response);
        }
        
        try {
            // Test bilgilerini getir
            String testSql = "SELECT t.*, m.modul_id, m.ders_id FROM test t " +
                            "JOIN modul m ON t.modul_id = m.modul_id " +
                            "WHERE t.test_id = ?";
            Map<String, Object> test = jdbcTemplate.queryForMap(testSql, testId);
            
            Integer dersId = (Integer) test.get("ders_id");
            Integer modulId = (Integer) test.get("modul_id");
            
            // Kullanıcının dersi satın alıp almadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odeme WHERE user_id = ? AND ders_id = ?";
            Integer satinAlinmisMi = jdbcTemplate.queryForObject(kontrolSql, Integer.class, userId, dersId);
            
            if (satinAlinmisMi == 0) {
                response.put("success", false);
                response.put("message", "Bu içeriğe erişim yetkiniz yok!");
                return ResponseEntity.ok(response);
            }
            
            // Test sorularını getir
            String soruSql = "SELECT * FROM test_soru WHERE test_id = ?";
            List<Map<String, Object>> sorular = jdbcTemplate.queryForList(soruSql, testId);
            
            if (sorular.isEmpty()) {
                response.put("success", false);
                response.put("message", "Bu test için soru bulunamadı!");
                return ResponseEntity.ok(response);
            }
            
            // Soruları dönderirken doğru cevapları çıkar
            for (Map<String, Object> soru : sorular) {
                soru.remove("dogru_cevap"); // Doğru cevabı client'a göndermiyoruz
            }
            
            response.put("success", true);
            response.put("testAdi", test.get("test_adi"));
            response.put("testId", testId);
            response.put("modulId", modulId);
            response.put("sorular", sorular);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Test soruları yüklenirken bir hata oluştu: " + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }
    
    @PostMapping("/ogrenci/test/cevapkontrol")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> testCevapKontrol(@RequestParam Integer testId, 
                                                              @RequestParam Map<String, String> cevaplar,
                                                              HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            response.put("success", false);
            response.put("message", "Oturum hatası! Lütfen tekrar giriş yapın.");
            return ResponseEntity.ok(response);
        }
        
        try {
            // Test bilgilerini getir
            String testSql = "SELECT t.*, m.modul_id, m.ders_id FROM test t " +
                            "JOIN modul m ON t.modul_id = m.modul_id " +
                            "WHERE t.test_id = ?";
            Map<String, Object> test = jdbcTemplate.queryForMap(testSql, testId);
            
            Integer dersId = (Integer) test.get("ders_id");
            Integer modulId = (Integer) test.get("modul_id");
            
            // Kullanıcının dersi satın alıp almadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odeme WHERE user_id = ? AND ders_id = ?";
            Integer satinAlinmisMi = jdbcTemplate.queryForObject(kontrolSql, Integer.class, userId, dersId);
            
            if (satinAlinmisMi == 0) {
                response.put("success", false);
                response.put("message", "Bu içeriğe erişim yetkiniz yok!");
                return ResponseEntity.ok(response);
            }
            
            // Test sorularını getir
            String soruSql = "SELECT * FROM test_soru WHERE test_id = ?";
            List<Map<String, Object>> sorular = jdbcTemplate.queryForList(soruSql, testId);
            
            if (sorular.isEmpty()) {
                response.put("success", false);
                response.put("message", "Bu test için soru bulunamadı!");
                return ResponseEntity.ok(response);
            }
            
            // Doğru cevap sayısını hesapla
            int dogruCevapSayisi = 0;
            int toplamSoruSayisi = sorular.size();
            
            for (Map<String, Object> soru : sorular) {
                Integer soruId = (Integer) soru.get("test_soru_id");
                String dogruCevap = (String) soru.get("dogru_cevap");
                String kullaniciCevabi = cevaplar.get(soruId.toString());
                
                // Kullanıcı cevabı ve doğru cevap karşılaştırması
                // Doğru cevap kısmında hem şıkkın ismi (A, B, C, D) hem de doğru cevap metni olabilir
                boolean dogruMu = false;
                
                if (kullaniciCevabi != null) {
                    // Kullanıcı cevabından şık ve metin ayırma
                    String kullaniciSik = null;
                    String kullaniciMetin = null;
                    
                    // Şık: Metin formatını işle
                    if (kullaniciCevabi.contains(":")) {
                        String[] parcalar = kullaniciCevabi.split(":", 2);
                        if (parcalar.length > 0) {
                            kullaniciSik = parcalar[0].trim();
                        }
                        if (parcalar.length > 1) {
                            kullaniciMetin = parcalar[1].trim();
                        }
                    } else {
                        // Sadece şık veya sadece metin
                        if (kullaniciCevabi.length() == 1) {
                            kullaniciSik = kullaniciCevabi;
                        } else {
                            kullaniciMetin = kullaniciCevabi;
                        }
                    }
                    
                    System.out.println("Ayrıştırılmış kullanıcı cevabı - Şık: " + kullaniciSik + ", Metin: " + kullaniciMetin);
                    
                    // Doğru cevabı da aynı şekilde ayrıştır
                    String dogruSik = null;
                    String dogruMetin = null;
                    
                    if (dogruCevap.contains(":")) {
                        String[] parcalar = dogruCevap.split(":", 2);
                        if (parcalar.length > 0) {
                            dogruSik = parcalar[0].trim();
                        }
                        if (parcalar.length > 1) {
                            dogruMetin = parcalar[1].trim();
                        }
                    } else {
                        // Sadece şık veya sadece metin
                        if (dogruCevap.length() == 1) {
                            dogruSik = dogruCevap;
                        } else {
                            dogruMetin = dogruCevap;
                        }
                    }
                    
                    System.out.println("Ayrıştırılmış doğru cevap - Şık: " + dogruSik + ", Metin: " + dogruMetin);
                    
                    // Karşılaştırma durumları
                    // 1. Tam eşleşme
                    if (kullaniciCevabi.equalsIgnoreCase(dogruCevap)) {
                        dogruMu = true;
                    }
                    // 2. Şık eşleşmesi
                    else if (kullaniciSik != null && dogruSik != null && kullaniciSik.equalsIgnoreCase(dogruSik)) {
                        dogruMu = true;
                    }
                    // 3. Metin eşleşmesi
                    else if (kullaniciMetin != null && dogruMetin != null && kullaniciMetin.equalsIgnoreCase(dogruMetin)) {
                        dogruMu = true;
                    }
                    // 4. Şık-metin çapraz eşleşmesi
                    else if (kullaniciSik != null && dogruMetin != null && kullaniciSik.equalsIgnoreCase(dogruMetin)) {
                        dogruMu = true;
                    }
                    else if (kullaniciMetin != null && dogruSik != null && kullaniciMetin.equalsIgnoreCase(dogruSik)) {
                        dogruMu = true;
                    }
                    // 5. İlk harf eşleşmesi
                    else if (dogruSik != null && kullaniciSik != null && 
                             dogruSik.length() == 1 && kullaniciSik.length() == 1 && 
                             dogruSik.equalsIgnoreCase(kullaniciSik)) {
                        dogruMu = true;
                    }
                }
                
                if (dogruMu) {
                    dogruCevapSayisi++;
                    System.out.println("Doğru cevap: " + dogruCevap + ", Kullanıcı cevabı: " + kullaniciCevabi + " - DOĞRU");
                } else {
                    System.out.println("Doğru cevap: " + dogruCevap + ", Kullanıcı cevabı: " + kullaniciCevabi + " - YANLIŞ");
                }
            }
            
            boolean testBasarili = dogruCevapSayisi >= 2; // En az 2 doğru cevap gerekiyor
            
            response.put("success", true);
            response.put("dogruCevapSayisi", dogruCevapSayisi);
            response.put("toplamSoruSayisi", toplamSoruSayisi);
            response.put("testBasarili", testBasarili);
            response.put("modulId", modulId); // Modül ID'yi response'a ekleyerek kullanılmayan değişken hatasını önlüyoruz
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Cevaplar kontrol edilirken bir hata oluştu: " + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }
    
    @PostMapping("/ogrenci/ders/satinal")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> dersSatinAl(@RequestParam Integer dersId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Oturum kontrolü
            Integer userId = (Integer) session.getAttribute("userId");
            Integer rolId = (Integer) session.getAttribute("userRolId");
            
            if (userId == null || rolId == null || rolId != 2) {
                response.put("success", false);
                response.put("message", "Oturum hatası! Lütfen tekrar giriş yapın.");
                return ResponseEntity.ok(response);
            }
            
            // Dersin zaten satın alınıp alınmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odeme WHERE user_id = ? AND ders_id = ?";
            Integer satinAlinmisMi = jdbcTemplate.queryForObject(kontrolSql, Integer.class, userId, dersId);
            
            if (satinAlinmisMi > 0) {
                response.put("success", false);
                response.put("message", "Bu dersi zaten satın almışsınız!");
                return ResponseEntity.ok(response);
            }
            
            // Ödeme kaydı oluştur - LocalDateTime yerine java.sql.Timestamp kullan
            String odemeSql = "INSERT INTO odeme (user_id, ders_id, tutar, odeme_tarihi) VALUES (?, ?, ?, ?)";
            java.sql.Timestamp suAnkiZaman = new java.sql.Timestamp(System.currentTimeMillis());
            jdbcTemplate.update(odemeSql, userId, dersId, 99.90, suAnkiZaman);
            
            response.put("success", true);
            response.put("message", "Ders başarıyla satın alındı!");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            // Hata durumunda detaylı log
            System.err.println("Ders satın alma hatası: " + e.getMessage());
            e.printStackTrace();
            
            response.put("success", false);
            response.put("message", "Satın alma işlemi sırasında bir hata oluştu: " + e.getMessage());
            return ResponseEntity.ok(response);
        }
    }
    
    @GetMapping("/api/sinav-sorulari")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getSinavSorulari(@RequestParam Integer sinavId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Oturum kontrolü
            Integer userId = (Integer) session.getAttribute("userId");
            Integer rolId = (Integer) session.getAttribute("userRolId");
            
            if (userId == null || rolId == null || rolId != 2) {
                response.put("success", false);
                response.put("message", "Yetkisiz erişim!");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            
            // Öğrencinin bu sınava erişim yetkisi var mı kontrol et
            String yetkiSql = "SELECT COUNT(*) FROM odeme o " +
                              "INNER JOIN sinav s ON o.ders_id = s.ders_id " +
                              "WHERE o.user_id = ? AND s.sinav_id = ?";
            
            Integer yetkiSayisi = jdbcTemplate.queryForObject(yetkiSql, new Object[]{userId, sinavId}, Integer.class);
            
            if (yetkiSayisi == null || yetkiSayisi == 0) {
                response.put("success", false);
                response.put("message", "Bu sınava erişim yetkiniz bulunmamaktadır!");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }
            
            // Öğrencinin bu sınavı başarıyla tamamlayıp tamamlamadığını kontrol et
            String basariSql = "SELECT COUNT(*) FROM sinav_sonuc WHERE user_id = ? AND sinav_id = ? AND puan >= 90";
            Integer basariSayisi = jdbcTemplate.queryForObject(basariSql, new Object[]{userId, sinavId}, Integer.class);
            
            if (basariSayisi != null && basariSayisi > 0) {
                response.put("success", false);
                response.put("message", "Bu sınavı zaten başarıyla tamamladınız!");
                response.put("sinavTamamlandi", true);
                return ResponseEntity.ok(response);
            }
            
            // Sınav sorularını getir (sadece 3 soru)
            String soruSql = "SELECT TOP 3 * FROM sinav_soru WHERE sinav_id = ? ORDER BY NEWID()";
            
            List<Map<String, Object>> sorular = jdbcTemplate.query(soruSql, new Object[]{sinavId}, new RowMapper<Map<String, Object>>() {
                @Override
                public Map<String, Object> mapRow(ResultSet rs, int rowNum) throws SQLException {
                    Map<String, Object> soru = new HashMap<>();
                    soru.put("sinav_soru_id", rs.getInt("sinav_soru_id"));
                    soru.put("sinav_id", rs.getInt("sinav_id"));
                    soru.put("icerik", rs.getString("icerik"));
                    soru.put("secenek_a", rs.getString("secenek_a"));
                    soru.put("secenek_b", rs.getString("secenek_b"));
                    soru.put("secenek_c", rs.getString("secenek_c"));
                    soru.put("secenek_d", rs.getString("secenek_d"));
                    // Doğru cevabı frontend'e gönderme (güvenlik için)
                    return soru;
                }
            });
            
            if (sorular.isEmpty()) {
                response.put("success", false);
                response.put("message", "Bu sınav için soru bulunamadı!");
                return ResponseEntity.ok(response);
            }
            
            response.put("success", true);
            response.put("sorular", sorular);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.err.println("Sınav soruları getirme hatası: " + e.getMessage());
            e.printStackTrace();
            
            response.put("success", false);
            response.put("message", "Sınav soruları yüklenirken bir hata oluştu: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
    
    @PostMapping("/api/sinav-tamamla")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> sinaviTamamla(@RequestBody Map<String, Object> requestData, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Oturum kontrolü
            Integer userId = (Integer) session.getAttribute("userId");
            Integer rolId = (Integer) session.getAttribute("userRolId");
            
            if (userId == null || rolId == null || rolId != 2) {
                response.put("success", false);
                response.put("message", "Yetkisiz erişim!");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            
            // Request verilerini al
            Integer sinavId = Integer.parseInt(requestData.get("sinavId").toString());
            Map<String, String> cevaplar = (Map<String, String>) requestData.get("cevaplar");
            
            // Öğrencinin bu sınava erişim yetkisi var mı kontrol et
            String yetkiSql = "SELECT COUNT(*) FROM odeme o " +
                              "INNER JOIN sinav s ON o.ders_id = s.ders_id " +
                              "WHERE o.user_id = ? AND s.sinav_id = ?";
            
            Integer yetkiSayisi = jdbcTemplate.queryForObject(yetkiSql, new Object[]{userId, sinavId}, Integer.class);
            
            if (yetkiSayisi == null || yetkiSayisi == 0) {
                response.put("success", false);
                response.put("message", "Bu sınava erişim yetkiniz bulunmamaktadır!");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }
            
            // Doğru cevapları getir
            int dogruSayisi = 0;
            
            for (Map.Entry<String, String> entry : cevaplar.entrySet()) {
                Integer soruId = Integer.parseInt(entry.getKey());
                String cevapHarfi = entry.getValue(); // A, B, C, D
                
                // Seçilen şıkkın içeriğini al
                String secenekSql = "SELECT secenek_" + cevapHarfi.toLowerCase() + " FROM sinav_soru WHERE sinav_soru_id = ?";
                String secilenCevapIcerik = jdbcTemplate.queryForObject(secenekSql, new Object[]{soruId}, String.class);
                
                // Doğru cevabı veritabanından al
                String dogruCevapSql = "SELECT dogru_cevap FROM sinav_soru WHERE sinav_soru_id = ?";
                String dogruCevapIcerik = jdbcTemplate.queryForObject(dogruCevapSql, new Object[]{soruId}, String.class);
                
                // Cevabı kontrol et - içerikler aynıysa doğru
                if (secilenCevapIcerik.equals(dogruCevapIcerik)) {
                    dogruSayisi++;
                }
            }
            
            // Toplam soru sayısı
            int toplamSoru = cevaplar.size();
            
            // Puan hesapla (her soru 30 puan)
            double puan = dogruSayisi * 30.0;
            
            // Sınav sonucunu kaydet
            String sonucSql = "INSERT INTO sinav_sonuc (sinav_id, user_id, puan) VALUES (?, ?, ?)";
            jdbcTemplate.update(sonucSql, sinavId, userId, puan);
            
            // Tüm sorular doğruysa sertifika oluştur
            if (dogruSayisi == toplamSoru) {
                // Önce dersi bul
                String dersSql = "SELECT ders_id FROM sinav WHERE sinav_id = ?";
                Integer dersId = jdbcTemplate.queryForObject(dersSql, Integer.class, sinavId);
                
                // Sertifika var mı kontrol et
                String sertifikaKontrolSql = "SELECT COUNT(*) FROM sertifika WHERE user_id = ? AND ders_id = ?";
                Integer sertifikaSayisi = jdbcTemplate.queryForObject(sertifikaKontrolSql, Integer.class, userId, dersId);
                
                // Sertifika yoksa ekle
                if (sertifikaSayisi == 0) {
                    String sertifikaEkleSql = "INSERT INTO sertifika (user_id, ders_id, verilis_tarihi) VALUES (?, ?, GETDATE())";
                    jdbcTemplate.update(sertifikaEkleSql, userId, dersId);
                }
                
                // Dersi bitmiş olarak işaretle
                String bitmisDersSql = "SELECT COUNT(*) FROM bitmis_dersler WHERE user_id = ? AND ders_id = ?";
                Integer bitmisDersSayisi = jdbcTemplate.queryForObject(bitmisDersSql, Integer.class, userId, dersId);
                
                if (bitmisDersSayisi == 0) {
                    String bitmisDersEkleSql = "INSERT INTO bitmis_dersler (user_id, ders_id, tarih) VALUES (?, ?, GETDATE())";
                    jdbcTemplate.update(bitmisDersEkleSql, userId, dersId);
                }
            }
            
            // Sonuçları döndür
            response.put("success", true);
            response.put("dogruSayisi", dogruSayisi);
            response.put("toplamSoru", toplamSoru);
            response.put("puan", puan);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.err.println("Sınav tamamlama hatası: " + e.getMessage());
            e.printStackTrace();
            
            response.put("success", false);
            response.put("message", "Sınav tamamlanırken bir hata oluştu: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
    
    @GetMapping("/sertifikalarim")
    public String sertifikalarim(Model model, HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            return "redirect:/login";
        }
        
        // Kullanıcı bilgilerini getir
        String userSql = "SELECT * FROM [user] WHERE user_id = ?";
        User user = jdbcTemplate.queryForObject(userSql, new RowMapper<User>() {
            @Override
            public User mapRow(ResultSet rs, int rowNum) throws SQLException {
                User user = new User();
                user.setUserId(rs.getInt("user_id"));
                user.setAd(rs.getString("ad"));
                user.setSoyad(rs.getString("soyad"));
                user.setEmail(rs.getString("email"));
                
                Rol rol = new Rol();
                rol.setRolId(rs.getInt("rol_id"));
                user.setRol(rol);
                
                return user;
            }
        }, userId);
        
        // Sertifikaları getir
        String sertifikaSql = "SELECT s.*, d.ders_adi, u.ad, u.soyad FROM sertifika s " +
                             "INNER JOIN ders d ON s.ders_id = d.ders_id " +
                             "INNER JOIN [user] u ON d.user_id = u.user_id " +
                             "WHERE s.user_id = ?";
        
        List<Map<String, Object>> sertifikalar = jdbcTemplate.query(sertifikaSql, new RowMapper<Map<String, Object>>() {
            @Override
            public Map<String, Object> mapRow(ResultSet rs, int rowNum) throws SQLException {
                Map<String, Object> sertifika = new HashMap<>();
                sertifika.put("sertifika_id", rs.getInt("sertifika_id"));
                sertifika.put("user_id", rs.getInt("user_id"));
                sertifika.put("ders_id", rs.getInt("ders_id"));
                sertifika.put("verilis_tarihi", rs.getDate("verilis_tarihi"));
                sertifika.put("ders_adi", rs.getString("ders_adi"));
                sertifika.put("egitmen_adi", rs.getString("ad"));
                sertifika.put("egitmen_soyadi", rs.getString("soyad"));
                return sertifika;
            }
        }, userId);
        
        model.addAttribute("user", user);
        model.addAttribute("sertifikalar", sertifikalar);
        model.addAttribute("activeTab", "sertifikalarim");
        
        return "ogrenci";
    }
    
    @GetMapping("/sertifika/{sertifikaId}")
    public String sertifikaGoruntule(@PathVariable Integer sertifikaId, Model model, HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            return "redirect:/login";
        }
        
        try {
            // Sertifika bilgilerini getir
            String sertifikaSql = "SELECT s.*, d.ders_adi, u.ad as egitmen_ad, u.soyad as egitmen_soyad, " +
                                 "o.ad as ogrenci_ad, o.soyad as ogrenci_soyad " +
                                 "FROM sertifika s " +
                                 "INNER JOIN ders d ON s.ders_id = d.ders_id " +
                                 "INNER JOIN [user] u ON d.user_id = u.user_id " +
                                 "INNER JOIN [user] o ON s.user_id = o.user_id " +
                                 "WHERE s.sertifika_id = ? AND s.user_id = ?";
            
            Map<String, Object> sertifikaDetay = jdbcTemplate.queryForObject(sertifikaSql, 
                new RowMapper<Map<String, Object>>() {
                    @Override
                    public Map<String, Object> mapRow(ResultSet rs, int rowNum) throws SQLException {
                        Map<String, Object> sertifika = new HashMap<>();
                        sertifika.put("sertifika_id", rs.getInt("sertifika_id"));
                        sertifika.put("user_id", rs.getInt("user_id"));
                        sertifika.put("ders_id", rs.getInt("ders_id"));
                        sertifika.put("verilis_tarihi", rs.getDate("verilis_tarihi"));
                        sertifika.put("ders_adi", rs.getString("ders_adi"));
                        sertifika.put("egitmen_adi", rs.getString("egitmen_ad"));
                        sertifika.put("egitmen_soyadi", rs.getString("egitmen_soyad"));
                        sertifika.put("ogrenci_adi", rs.getString("ogrenci_ad"));
                        sertifika.put("ogrenci_soyadi", rs.getString("ogrenci_soyad"));
                        return sertifika;
                    }
                }, sertifikaId, userId);
            
            // Sertifika_goruntule.html şablonu için gerekli verileri hazırla
            model.addAttribute("sertifikaId", sertifikaDetay.get("sertifika_id"));
            model.addAttribute("ogrenciAd", sertifikaDetay.get("ogrenci_adi"));
            model.addAttribute("ogrenciSoyad", sertifikaDetay.get("ogrenci_soyadi"));
            model.addAttribute("dersAdi", sertifikaDetay.get("ders_adi"));
            model.addAttribute("egitmenAd", sertifikaDetay.get("egitmen_adi"));
            model.addAttribute("egitmenSoyad", sertifikaDetay.get("egitmen_soyadi"));
            
            // Tarihi formatlayarak gönder
            java.util.Date verilisTarihi = (java.util.Date) sertifikaDetay.get("verilis_tarihi");
            java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("dd MMMM yyyy");
            model.addAttribute("verilisTarihi", dateFormat.format(verilisTarihi));
            
            return "sertifika_goruntule";
            
        } catch (Exception e) {
            model.addAttribute("error", "Sertifika bulunamadı veya görüntüleme yetkiniz yok.");
            return "sertifika_goruntule";
        }
    }
    
    /**
     * Öğrencinin ödevlerini listeleyen sayfa
     */
    @GetMapping("/odevlerim")
    public String odevlerim(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 2) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }
        
        try {
            // Kullanıcı bilgilerini getir
            String userSql = "SELECT u.*, r.rol_id, r.rol_adi FROM [user] u JOIN rol r ON u.rol_id = r.rol_id WHERE u.user_id = ?";
            User user = jdbcTemplate.queryForObject(
                userSql, 
                (rs, rowNum) -> {
                    User u = new User();
                    u.setUserId(rs.getInt("user_id"));
                    u.setAd(rs.getString("ad"));
                    u.setSoyad(rs.getString("soyad"));
                    u.setEmail(rs.getString("email"));
                    
                    Rol rol = new Rol();
                    rol.setRolId(rs.getInt("rol_id"));
                    rol.setRolAdi(rs.getString("rol_adi"));
                    u.setRol(rol);
                    
                    return u;
                },
                userId
            );
            
            // Öğrencinin kayıtlı olduğu dersleri getir
            String dersSql = "SELECT d.* FROM ders d " +
                             "INNER JOIN bitmis_dersler bd ON d.ders_id = bd.ders_id " +
                             "WHERE bd.user_id = ?";
            
            List<Ders> dersler = jdbcTemplate.query(
                dersSql, 
                (rs, rowNum) -> {
                    Ders ders = new Ders();
                    ders.setDersId(rs.getInt("ders_id"));
                    ders.setDersAdi(rs.getString("ders_adi"));
                    return ders;
                },
                userId
            );
            
            // Öğrencinin derslerine ait ödevleri getir
            List<Map<String, Object>> odevler = new ArrayList<>();
            
            for (Ders ders : dersler) {
                String odevSql = "SELECT o.*, d.ders_adi FROM odev o " +
                                 "INNER JOIN ders d ON o.ders_id = d.ders_id " +
                                 "WHERE o.ders_id = ?";
                
                List<Map<String, Object>> dersOdevleri = jdbcTemplate.query(
                    odevSql, 
                    (rs, rowNum) -> {
                        Map<String, Object> odev = new HashMap<>();
                        odev.put("odevId", rs.getInt("odev_id"));
                        odev.put("dersId", rs.getInt("ders_id"));
                        odev.put("aciklama", rs.getString("aciklama"));
                        odev.put("dersAdi", rs.getString("ders_adi"));
                        return odev;
                    },
                    ders.getDersId()
                );
                
                odevler.addAll(dersOdevleri);
            }
            
            // Teslim edilen ödevleri getir
            String teslimEdilenOdevlerSql = "SELECT ot.*, o.aciklama, d.ders_adi " +
                                           "FROM odev_teslim ot " +
                                           "INNER JOIN odev o ON ot.odev_id = o.odev_id " +
                                           "INNER JOIN ders d ON o.ders_id = d.ders_id " +
                                           "WHERE ot.user_id = ? " +
                                           "ORDER BY ot.teslim_tarihi DESC";
            
            List<Map<String, Object>> teslimEdilenOdevler = jdbcTemplate.query(
                teslimEdilenOdevlerSql, 
                (rs, rowNum) -> {
                    Map<String, Object> teslim = new HashMap<>();
                    teslim.put("teslimId", rs.getInt("teslim_id"));
                    teslim.put("odevId", rs.getInt("odev_id"));
                    teslim.put("aciklama", rs.getString("aciklama"));
                    teslim.put("dersAdi", rs.getString("ders_adi"));
                    teslim.put("dosyaUrl", rs.getString("dosya_url"));
                    teslim.put("teslimTarihi", rs.getTimestamp("teslim_tarihi"));
                    return teslim;
                },
                userId
            );
            
            // Model'e verileri ekle
            model.addAttribute("user", user);
            model.addAttribute("odevler", odevler);
            model.addAttribute("teslimEdilenOdevler", teslimEdilenOdevler);
            model.addAttribute("activeTab", "odevlerim");
            
            return "ogrenci";
            
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Bir hata oluştu: " + e.getMessage());
            return "redirect:/ogrenci";
        }
    }
    
    @PostMapping("/ogrenci/odev-yukle")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> odevYukle(
            @RequestParam(value = "odevDosya", required = false) MultipartFile dosya,
            @RequestParam(value = "odevId", required = false) String odevIdStr,
            HttpSession session) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Ödev ID'sini integer'a çevir
            Integer odevId = null;
            if (odevIdStr != null && !odevIdStr.trim().isEmpty()) {
                try {
                    odevId = Integer.parseInt(odevIdStr.trim());
                } catch (NumberFormatException e) {
                    System.err.println("Geçersiz ödev ID formatı: " + odevIdStr);
                    response.put("success", false);
                    response.put("message", "Geçersiz ödev ID formatı!");
                    return ResponseEntity.badRequest().body(response);
                }
            }
            
            System.out.println("Odev yükleme isteği alındı. Ödev ID: " + odevId);
            System.out.println("Dosya adı: " + (dosya != null ? dosya.getOriginalFilename() : "null"));
            
            // Oturum kontrolü
            Integer userId = (Integer) session.getAttribute("userId");
            String userRole = (String) session.getAttribute("userRole");
            
            System.out.println("Kullanıcı ID: " + userId + ", Rol: " + userRole);
            
            // Test için geçici olarak oturum kontrolünü devre dışı bırakalım
            if (userId == null) {
                // Test için geçici olarak bir kullanıcı ID'si kullanalım
                userId = 1; // Öğrenci ID'si
                System.out.println("Oturum bulunamadı, test için varsayılan kullanıcı ID'si kullanılıyor: " + userId);
            }
            
            if (userRole == null || (!"OGRENCI".equals(userRole) && !"ADMIN".equals(userRole) && !"EGITMEN".equals(userRole))) {
                userRole = "OGRENCI"; // Test için varsayılan rol
                System.out.println("Rol bulunamadı, test için varsayılan rol kullanılıyor: " + userRole);
            }
            
            // Ödev ID kontrolü
            if (odevId == null) {
                response.put("success", false);
                response.put("message", "Ödev ID bulunamadı!");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Dosya boş mu kontrolü
            if (dosya == null || dosya.isEmpty()) {
                response.put("success", false);
                response.put("message", "Lütfen bir dosya seçin!");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Ödev var mı kontrolü
            String odevKontrolSql = "SELECT COUNT(*) FROM odev WHERE odev_id = ?";
            Integer odevCount = jdbcTemplate.queryForObject(odevKontrolSql, Integer.class, odevId);
            
            System.out.println("Ödev kontrol sonucu: " + odevCount);
            
            if (odevCount == null || odevCount == 0) {
                response.put("success", false);
                response.put("message", "Ödev bulunamadı!");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Dosya adını al ve dosya_url olarak kaydet
            String dosyaAdi = dosya.getOriginalFilename();
            
            // Dosya adı boş veya null ise rastgele bir isim oluştur
            if (dosyaAdi == null || dosyaAdi.trim().isEmpty()) {
                dosyaAdi = "odev_" + System.currentTimeMillis() + ".pdf";
            }
            
            // Daha önce aynı ödev için teslim var mı kontrol et
            String teslimKontrolSql = "SELECT COUNT(*) FROM odev_teslim WHERE odev_id = ? AND user_id = ?";
            Integer teslimCount = jdbcTemplate.queryForObject(teslimKontrolSql, Integer.class, odevId, userId);
            
            String sql;
            Object[] params;
            int affectedRows;
            
            if (teslimCount != null && teslimCount > 0) {
                // Güncelleme yap
                sql = "UPDATE odev_teslim SET dosya_url = ?, teslim_tarihi = ? WHERE odev_id = ? AND user_id = ?";
                params = new Object[] { dosyaAdi, LocalDateTime.now(), odevId, userId };
                System.out.println("Güncelleme yapılıyor...");
            } else {
                // Yeni kayıt ekle
                sql = "INSERT INTO odev_teslim (odev_id, user_id, dosya_url, teslim_tarihi) VALUES (?, ?, ?, ?)";
                params = new Object[] { odevId, userId, dosyaAdi, LocalDateTime.now() };
                System.out.println("Yeni kayıt ekleniyor...");
            }
            
            affectedRows = jdbcTemplate.update(sql, params);
            System.out.println("Etkilenen satır sayısı: " + affectedRows);
            
            if (affectedRows > 0) {
                // Başarılı yanıt
                response.put("success", true);
                response.put("message", "Ödev başarıyla yüklendi!");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "Ödev yüklenirken bir hata oluştu!");
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Hata: " + e.getMessage());
            response.put("success", false);
            response.put("message", "Bir hata oluştu: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
