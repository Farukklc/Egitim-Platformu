package com.java.EgitimPlatformu.controllers;

import org.springframework.dao.EmptyResultDataAccessException;

import com.java.EgitimPlatformu.models.Ders;
import com.java.EgitimPlatformu.models.Kategori;
import com.java.EgitimPlatformu.models.Modul;
import com.java.EgitimPlatformu.models.Odev;
import com.java.EgitimPlatformu.models.OdevTeslim;
import com.java.EgitimPlatformu.models.Sertifika;
import com.java.EgitimPlatformu.models.Sinav;
import com.java.EgitimPlatformu.models.SinavSoru;
import com.java.EgitimPlatformu.models.SinavSonuc;
import com.java.EgitimPlatformu.models.Soru;
import com.java.EgitimPlatformu.models.Test;
import com.java.EgitimPlatformu.models.TestSoru;
import com.java.EgitimPlatformu.models.User;
import com.java.EgitimPlatformu.models.Video;
import com.java.EgitimPlatformu.models.Yorum;
import com.java.EgitimPlatformu.repositories.OdevRepository;
import com.java.EgitimPlatformu.repositories.OdevTeslimRepository;
import com.java.EgitimPlatformu.repositories.SinavSoruRepository;
import com.java.EgitimPlatformu.repositories.SinavSonucRepository;
import com.java.EgitimPlatformu.repositories.SertifikaRepository;
import com.java.EgitimPlatformu.repositories.YorumRepository;
// Repository sınıfları gerektiğinde kullanılacak
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
public class EgitmenController {

    private final JdbcTemplate jdbcTemplate;
    private final SinavSoruRepository sinavSoruRepository;
    private final SinavSonucRepository sinavSonucRepository;
    private final OdevRepository odevRepository;
    private final OdevTeslimRepository odevTeslimRepository;
    private final YorumRepository yorumRepository;
    private final SertifikaRepository sertifikaRepository;

    @Autowired
    public EgitmenController(JdbcTemplate jdbcTemplate, SinavSoruRepository sinavSoruRepository, SinavSonucRepository sinavSonucRepository, OdevRepository odevRepository, OdevTeslimRepository odevTeslimRepository, YorumRepository yorumRepository, SertifikaRepository sertifikaRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.sinavSoruRepository = sinavSoruRepository;
        this.sinavSonucRepository = sinavSonucRepository;
        this.odevRepository = odevRepository;
        this.odevTeslimRepository = odevTeslimRepository;
        this.yorumRepository = yorumRepository;
        this.sertifikaRepository = sertifikaRepository;
    }

    @GetMapping("/egitmen")
    public String egitmen(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        // Yorumları getir
        try {
            Integer userId = (Integer) session.getAttribute("userId");
            if (userId != null) {
                // Eğitmenin derslerine ait yorumları getir
                List<Yorum> yorumlar = jdbcTemplate.query(
                    "SELECT y.*, u.*, d.* FROM yorum y " +
                    "JOIN [user] u ON y.user_id = u.user_id " +
                    "JOIN ders d ON y.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY y.tarih DESC",
                    (rs, rowNum) -> {
                        Yorum yorum = new Yorum();
                        yorum.setYorumId(rs.getInt("yorum_id"));
                        yorum.setYorumMetni(rs.getString("yorum_metni"));
                        
                        if (rs.getTimestamp("tarih") != null) {
                            yorum.setTarih(rs.getTimestamp("tarih").toLocalDateTime());
                        }
                        
                        User user = new User();
                        user.setUserId(rs.getInt("user_id"));
                        user.setAd(rs.getString("ad"));
                        user.setSoyad(rs.getString("soyad"));
                        user.setEmail(rs.getString("email"));
                        
                        Ders ders = new Ders();
                        ders.setDersId(rs.getInt("ders_id"));
                        ders.setDersAdi(rs.getString("ders_adi"));
                        
                        yorum.setUser(user);
                        yorum.setDers(ders);
                        
                        return yorum;
                    },
                    userId
                );
                
                model.addAttribute("yorumlar", yorumlar);
            }
        } catch (Exception e) {
            System.out.println("Yorumlar getirilirken hata: " + e.getMessage());
            e.printStackTrace();
            // Hata durumunda boş liste gönder
            model.addAttribute("yorumlar", new ArrayList<>());
        }

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null) {
            // Yetkisiz erişim
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Kullanıcı bilgilerini getir
            String userSql = "SELECT user_id, ad, soyad, email FROM [user] WHERE user_id = ?";
            User user = jdbcTemplate.queryForObject(userSql, (rs, rowNum) -> {
                User u = new User();
                u.setUserId(rs.getInt("user_id"));
                u.setAd(rs.getString("ad"));
                u.setSoyad(rs.getString("soyad"));
                u.setEmail(rs.getString("email"));
                return u;
            }, userId);

            // Eğitmenin derslerini getir
            String dersSql = "SELECT d.ders_id, d.ders_adi, k.kategori_id, k.kategori_adi " +
                    "FROM ders d " +
                    "JOIN kategori k ON d.kategori_id = k.kategori_id " +
                    "WHERE d.user_id = ?";

            List<Ders> dersler = new ArrayList<>();
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(dersSql, userId);

            for (Map<String, Object> row : rows) {
                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));

                Kategori kategori = new Kategori();
                kategori.setKategoriId((Integer) row.get("kategori_id"));
                kategori.setKategoriAdi((String) row.get("kategori_adi"));

                ders.setKategori(kategori);
                dersler.add(ders);
            }

            // Tüm kategorileri getir
            List<Kategori> kategoriler = jdbcTemplate.query(
                    "SELECT * FROM kategori ORDER BY kategori_id",
                    (rs, rowNum) -> {
                        Kategori k = new Kategori();
                        k.setKategoriId(rs.getInt("kategori_id"));
                        k.setKategoriAdi(rs.getString("kategori_adi"));
                        return k;
                    }
            );

            // Eğitmenin derslerine ait modülleri getir
            String modulSql = "SELECT m.modul_id, m.modul_adi, m.ders_id, d.ders_adi " +
                    "FROM modul m " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY m.modul_id";

            List<Modul> moduller = new ArrayList<>();
            List<Map<String, Object>> modulRows = jdbcTemplate.queryForList(modulSql, userId);

            for (Map<String, Object> row : modulRows) {
                Modul modul = new Modul();
                modul.setModulId((Integer) row.get("modul_id"));
                modul.setModulAdi((String) row.get("modul_adi"));

                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));
                modul.setDers(ders);

                moduller.add(modul);
            }

            // Eğitmenin derslerine ait videoları getir
            String videoSql = "SELECT v.video_id, v.video_adi, v.video_url, v.modul_id, m.modul_adi, m.ders_id, d.ders_adi " +
                    "FROM video v " +
                    "JOIN modul m ON v.modul_id = m.modul_id " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY v.video_id";

            List<Video> videolar = new ArrayList<>();
            List<Map<String, Object>> videoRows = jdbcTemplate.queryForList(videoSql, userId);

            for (Map<String, Object> row : videoRows) {
                Video video = new Video();
                video.setVideoId((Integer) row.get("video_id"));
                video.setVideoAdi((String) row.get("video_adi"));
                video.setVideoUrl((String) row.get("video_url"));

                Modul modul = new Modul();
                modul.setModulId((Integer) row.get("modul_id"));
                modul.setModulAdi((String) row.get("modul_adi"));

                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));
                modul.setDers(ders);

                video.setModul(modul);
                video.setDers(ders);

                videolar.add(video);
            }

            // Eğitmenin derslerine ait soruları getir
            String soruSql = "SELECT s.soru_id, s.icerik, s.secenek_a, s.secenek_b, s.secenek_c, s.secenek_d, s.dogru_cevap, " +
                    "s.video_id, v.video_adi, s.modul_id, m.modul_adi, m.ders_id, d.ders_adi " +
                    "FROM soru s " +
                    "JOIN video v ON s.video_id = v.video_id " +
                    "JOIN modul m ON s.modul_id = m.modul_id " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY s.soru_id";

            List<Soru> sorular = new ArrayList<>();
            List<Map<String, Object>> soruRows = jdbcTemplate.queryForList(soruSql, userId);

            for (Map<String, Object> row : soruRows) {
                Soru soru = new Soru();
                soru.setSoruId((Integer) row.get("soru_id"));
                soru.setIcerik((String) row.get("icerik"));
                soru.setSecenekA((String) row.get("secenek_a"));
                soru.setSecenekB((String) row.get("secenek_b"));
                soru.setSecenekC((String) row.get("secenek_c"));
                soru.setSecenekD((String) row.get("secenek_d"));
                soru.setDogruCevap((String) row.get("dogru_cevap"));

                Video video = new Video();
                video.setVideoId((Integer) row.get("video_id"));
                video.setVideoAdi((String) row.get("video_adi"));

                Modul modul = new Modul();
                modul.setModulId((Integer) row.get("modul_id"));
                modul.setModulAdi((String) row.get("modul_adi"));

                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));
                
                // Ödev Teslimleri
                String odevTeslimSql = "SELECT ot.teslim_id, ot.dosya_url, ot.teslim_tarihi, " +
                        "o.odev_id, o.aciklama, " +
                        "u.user_id, u.ad, u.soyad, " +
                        "d.ders_id, d.ders_adi " +
                        "FROM odev_teslim ot " +
                        "JOIN odev o ON ot.odev_id = o.odev_id " +
                        "JOIN [user] u ON ot.user_id = u.user_id " +
                        "JOIN ders d ON o.ders_id = d.ders_id " +
                        "WHERE d.user_id = ? " +
                        "ORDER BY ot.teslim_id";

                List<OdevTeslim> odevTeslimleri = new ArrayList<>();
                List<Map<String, Object>> teslimRows = jdbcTemplate.queryForList(odevTeslimSql, userId);

                for (Map<String, Object> teslimRow : teslimRows) {
                    OdevTeslim odevTeslim = new OdevTeslim();
                    odevTeslim.setTeslimId((Integer) teslimRow.get("teslim_id"));
                    odevTeslim.setDosyaUrl((String) teslimRow.get("dosya_url"));
                    
                    if (teslimRow.get("teslim_tarihi") != null) {
                        odevTeslim.setTeslimTarihi(((java.sql.Timestamp) teslimRow.get("teslim_tarihi")).toLocalDateTime());
                    }
                    
                    Odev odev = new Odev();
                    odev.setOdevId((Integer) teslimRow.get("odev_id"));
                    odev.setAciklama((String) teslimRow.get("aciklama"));
                    
                    User ogrenci = new User();
                    ogrenci.setUserId((Integer) teslimRow.get("user_id"));
                    ogrenci.setAd((String) teslimRow.get("ad"));
                    ogrenci.setSoyad((String) teslimRow.get("soyad"));
                    
                    Ders odevDers = new Ders();
                    odevDers.setDersId((Integer) teslimRow.get("ders_id"));
                    odevDers.setDersAdi((String) teslimRow.get("ders_adi"));
                    
                    odev.setDers(odevDers);
                    odevTeslim.setOdev(odev);
                    odevTeslim.setUser(ogrenci);
                    
                    odevTeslimleri.add(odevTeslim);
                }
                
                model.addAttribute("odevTeslimleri", odevTeslimleri);
                
                // Yorumları getir
                String yorumSql = "SELECT y.yorum_id, y.yorum_metni, y.tarih, " +
                        "u.user_id, u.ad, u.soyad, u.email, " +
                        "d.ders_id, d.ders_adi " +
                        "FROM yorum y " +
                        "JOIN [user] u ON y.user_id = u.user_id " +
                        "JOIN ders d ON y.ders_id = d.ders_id " +
                        "WHERE d.user_id = ? " +
                        "ORDER BY y.tarih DESC";

                List<Yorum> yorumlar = new ArrayList<>();
                List<Map<String, Object>> yorumRows = jdbcTemplate.queryForList(yorumSql, userId);

                for (Map<String, Object> yorumRow : yorumRows) {
                    Yorum yorum = new Yorum();
                    yorum.setYorumId((Integer) yorumRow.get("yorum_id"));
                    yorum.setYorumMetni((String) yorumRow.get("yorum_metni"));
                    
                    if (yorumRow.get("tarih") != null) {
                        yorum.setTarih(((java.sql.Timestamp) yorumRow.get("tarih")).toLocalDateTime());
                    }
                    
                    User yorumUser = new User();
                    yorumUser.setUserId((Integer) yorumRow.get("user_id"));
                    yorumUser.setAd((String) yorumRow.get("ad"));
                    yorumUser.setSoyad((String) yorumRow.get("soyad"));
                    yorumUser.setEmail((String) yorumRow.get("email"));
                    
                    Ders yorumDers = new Ders();
                    yorumDers.setDersId((Integer) yorumRow.get("ders_id"));
                    yorumDers.setDersAdi((String) yorumRow.get("ders_adi"));
                    
                    yorum.setUser(yorumUser);
                    yorum.setDers(yorumDers);
                    
                    yorumlar.add(yorum);
                }
                
                model.addAttribute("yorumlar", yorumlar);

                modul.setDers(ders);
                video.setModul(modul);
                video.setDers(ders);

                soru.setVideo(video);
                soru.setModul(modul);

                sorular.add(soru);
            }

            // Eğitmenin derslerine ait testleri getir
            String testSql = "SELECT t.test_id, t.test_adi, t.modul_id, m.modul_adi, t.ders_id, d.ders_adi " +
                    "FROM test t " +
                    "JOIN modul m ON t.modul_id = m.modul_id " +
                    "JOIN ders d ON t.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY t.test_id";

            List<Test> testler = new ArrayList<>();
            List<Map<String, Object>> testRows = jdbcTemplate.queryForList(testSql, userId);

            for (Map<String, Object> row : testRows) {
                Test test = new Test();
                test.setTestId((Integer) row.get("test_id"));
                test.setTestAdi((String) row.get("test_adi"));

                Modul modul = new Modul();
                modul.setModulId((Integer) row.get("modul_id"));
                modul.setModulAdi((String) row.get("modul_adi"));

                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));

                modul.setDers(ders);
                test.setModul(modul);
                test.setDers(ders);

                testler.add(test);
            }

            // Eğitmenin derslerine ait test sorularını getir
            String testSoruSql = "SELECT ts.test_soru_id, ts.icerik, ts.secenek_a, ts.secenek_b, ts.secenek_c, ts.secenek_d, ts.dogru_cevap, " +
                    "t.test_id, t.test_adi, m.modul_id, m.modul_adi, d.ders_id, d.ders_adi " +
                    "FROM test_soru ts " +
                    "JOIN test t ON ts.test_id = t.test_id " +
                    "JOIN modul m ON t.modul_id = m.modul_id " +
                    "JOIN ders d ON t.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY ts.test_soru_id DESC";

            List<TestSoru> testSorular = new ArrayList<>();
            List<Map<String, Object>> testSoruRows = jdbcTemplate.queryForList(testSoruSql, userId);

            for (Map<String, Object> row : testSoruRows) {
                TestSoru testSoru = new TestSoru();
                testSoru.setTestSoruId((Integer) row.get("test_soru_id"));
                testSoru.setIcerik((String) row.get("icerik"));
                testSoru.setSecenekA((String) row.get("secenek_a"));
                testSoru.setSecenekB((String) row.get("secenek_b"));
                testSoru.setSecenekC((String) row.get("secenek_c"));
                testSoru.setSecenekD((String) row.get("secenek_d"));
                testSoru.setDogruCevap((String) row.get("dogru_cevap"));

                Test test = new Test();
                test.setTestId((Integer) row.get("test_id"));
                test.setTestAdi((String) row.get("test_adi"));

                Modul modul = new Modul();
                modul.setModulId((Integer) row.get("modul_id"));
                modul.setModulAdi((String) row.get("modul_adi"));

                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));

                modul.setDers(ders);
                test.setModul(modul);
                test.setDers(ders);

                testSoru.setTest(test);

                testSorular.add(testSoru);
            }

            // Eğitmenin derslerine ait sınavları getir
            String sinavSql = "SELECT s.sinav_id, s.aciklama, d.ders_id, d.ders_adi " +
                    "FROM sinav s " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY s.sinav_id DESC";

            List<Sinav> sinavlar = new ArrayList<>();
            List<Map<String, Object>> sinavRows = jdbcTemplate.queryForList(sinavSql, userId);

            for (Map<String, Object> row : sinavRows) {
                Sinav sinav = new Sinav();
                sinav.setSinavId((Integer) row.get("sinav_id"));
                sinav.setAciklama((String) row.get("aciklama"));

                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));

                sinav.setDers(ders);

                sinavlar.add(sinav);
            }

            // Eğitmenin derslerine ait sınav sorularını getir
            String sinavSoruSql = "SELECT ss.sinav_soru_id, ss.icerik, ss.secenek_a, ss.secenek_b, ss.secenek_c, ss.secenek_d, ss.dogru_cevap, " +
                    "ss.sinav_id, s.aciklama, s.ders_id, d.ders_adi " +
                    "FROM sinav_soru ss " +
                    "JOIN sinav s ON ss.sinav_id = s.sinav_id " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY ss.sinav_soru_id DESC";

            List<SinavSoru> sinavSorular = new ArrayList<>();
            List<Map<String, Object>> sinavSoruRows = jdbcTemplate.queryForList(sinavSoruSql, userId);

            for (Map<String, Object> row : sinavSoruRows) {
                SinavSoru sinavSoru = new SinavSoru();
                sinavSoru.setSinavSoruId((Integer) row.get("sinav_soru_id"));
                sinavSoru.setIcerik((String) row.get("icerik"));
                sinavSoru.setSecenekA((String) row.get("secenek_a"));
                sinavSoru.setSecenekB((String) row.get("secenek_b"));
                sinavSoru.setSecenekC((String) row.get("secenek_c"));
                sinavSoru.setSecenekD((String) row.get("secenek_d"));
                sinavSoru.setDogruCevap((String) row.get("dogru_cevap"));

                Sinav sinav = new Sinav();
                sinav.setSinavId((Integer) row.get("sinav_id"));
                sinav.setAciklama((String) row.get("aciklama"));

                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));

                sinav.setDers(ders);
                sinavSoru.setSinav(sinav);

                sinavSorular.add(sinavSoru);
            }

            // Eğitmenin derslerine ait sınav sonuçlarını getir
            String sinavSonucSql = "SELECT ss.sinav_sonuc_id, ss.sinav_id, s.aciklama, s.ders_id, d.ders_adi, " +
                    "ss.user_id, u.ad, u.soyad, ss.puan " +
                    "FROM sinav_sonuc ss " +
                    "JOIN sinav s ON ss.sinav_id = s.sinav_id " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "JOIN [user] u ON ss.user_id = u.user_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY ss.sinav_sonuc_id DESC";

            List<SinavSonuc> sinavSonuclar = new ArrayList<>();
            List<Map<String, Object>> sinavSonucRows = jdbcTemplate.queryForList(sinavSonucSql, userId);

            for (Map<String, Object> row : sinavSonucRows) {
                SinavSonuc sinavSonuc = new SinavSonuc();
                sinavSonuc.setSinavSonucId((Integer) row.get("sinav_sonuc_id"));

                Sinav sinav = new Sinav();
                sinav.setSinavId((Integer) row.get("sinav_id"));
                sinav.setAciklama((String) row.get("aciklama"));

                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));

                User ogrenci = new User();
                ogrenci.setUserId((Integer) row.get("user_id"));
                ogrenci.setAd((String) row.get("ad"));
                ogrenci.setSoyad((String) row.get("soyad"));

                sinav.setDers(ders);
                sinavSonuc.setSinav(sinav);
                sinavSonuc.setUser(ogrenci);
                sinavSonuc.setPuan((java.math.BigDecimal) row.get("puan"));

                sinavSonuclar.add(sinavSonuc);
            }

            // Öğrenci listesini getir (rol_id = 2 olan kullanıcılar)
            String ogrenciSql = "SELECT user_id, ad, soyad FROM [user] WHERE rol_id = 2 ORDER BY ad, soyad";
            List<User> ogrenciler = jdbcTemplate.query(ogrenciSql, (rs, rowNum) -> {
                User ogrenci = new User();
                ogrenci.setUserId(rs.getInt("user_id"));
                ogrenci.setAd(rs.getString("ad"));
                ogrenci.setSoyad(rs.getString("soyad"));
                return ogrenci;
            });

            model.addAttribute("user", user);
            model.addAttribute("dersler", dersler);
            model.addAttribute("kategoriler", kategoriler);
            model.addAttribute("moduller", moduller);
            model.addAttribute("videolar", videolar);
            model.addAttribute("sorular", sorular);
            model.addAttribute("testler", testler);
            model.addAttribute("testSorular", testSorular);
            // Eğitmenin derslerine ait ödevleri getir
            String odevSql = "SELECT o.odev_id, o.aciklama, d.ders_id, d.ders_adi " +
                    "FROM odev o " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY o.odev_id DESC";

            List<Odev> odevler = new ArrayList<>();
            List<Map<String, Object>> odevRows = jdbcTemplate.queryForList(odevSql, userId);

            for (Map<String, Object> row : odevRows) {
                Odev odev = new Odev();
                odev.setOdevId((Integer) row.get("odev_id"));
                odev.setAciklama((String) row.get("aciklama"));

                Ders ders = new Ders();
                ders.setDersId((Integer) row.get("ders_id"));
                ders.setDersAdi((String) row.get("ders_adi"));

                odev.setDers(ders);

                odevler.add(odev);
            }

            // Eğitmenin derslerine ait sertifikaları getir
            String sertifikaSql = "SELECT s.sertifika_id, s.verilis_tarihi, s.sertifika_url, " +
                    "u.user_id, u.ad, u.soyad, u.email, " +
                    "d.ders_id, d.ders_adi " +
                    "FROM sertifika s " +
                    "JOIN [user] u ON s.user_id = u.user_id " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE d.user_id = ? " +
                    "ORDER BY s.verilis_tarihi DESC";

            List<Sertifika> sertifikalar = jdbcTemplate.query(
                sertifikaSql,
                (rs, rowNum) -> {
                    Sertifika sertifika = new Sertifika();
                    sertifika.setSertifikaId(rs.getInt("sertifika_id"));
                    
                    if (rs.getTimestamp("verilis_tarihi") != null) {
                        sertifika.setVerilisTarihi(rs.getTimestamp("verilis_tarihi").toLocalDateTime());
                    }
                    
                    sertifika.setSertifikaUrl(rs.getString("sertifika_url"));
                    
                    User ogrenci = new User();
                    ogrenci.setUserId(rs.getInt("user_id"));
                    ogrenci.setAd(rs.getString("ad"));
                    ogrenci.setSoyad(rs.getString("soyad"));
                    ogrenci.setEmail(rs.getString("email"));
                    
                    Ders dersSertifika = new Ders();
                    dersSertifika.setDersId(rs.getInt("ders_id"));
                    dersSertifika.setDersAdi(rs.getString("ders_adi"));
                    
                    sertifika.setUser(ogrenci);
                    sertifika.setDers(dersSertifika);
                    
                    return sertifika;
                },
                userId
            );
            
            model.addAttribute("sinavlar", sinavlar);
            model.addAttribute("sinavSorular", sinavSorular);
            model.addAttribute("sinavSonuclar", sinavSonuclar);
            model.addAttribute("odevler", odevler);
            model.addAttribute("ogrenciler", ogrenciler);
            model.addAttribute("sertifikalar", sertifikalar);

            return "egitmen";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bir hata oluştu: " + e.getMessage());
            return "redirect:/login?error";
        }
    }

    // Test Soruları için CRUD işlemleri

    // Test Sorusu Ekleme (RequestParam ile)
    @PostMapping("/egitmen/test-soru/ekle-params")
    public String testSoruEkleWithParams(@RequestParam("testId") Integer testId,
                                         @RequestParam("icerik") String icerik,
                                         @RequestParam("secenekA") String secenekA,
                                         @RequestParam("secenekB") String secenekB,
                                         @RequestParam("secenekC") String secenekC,
                                         @RequestParam("secenekD") String secenekD,
                                         @RequestParam("dogruCevap") String dogruCevap,
                                         HttpSession session,
                                         RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Test'in eğitmene ait olup olmadığını kontrol et
            String testKontrolSql = "SELECT COUNT(*) FROM test t JOIN ders d ON t.ders_id = d.ders_id WHERE t.test_id = ? AND d.user_id = ?";
            int count = jdbcTemplate.queryForObject(testKontrolSql, Integer.class, testId, userId);

            if (count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu test size ait değil veya bulunamadı!");
                return "redirect:/egitmen";
            }

            // Test sorusunu ekle
            String sql = "INSERT INTO test_soru (test_id, icerik, secenek_a, secenek_b, secenek_c, secenek_d, dogru_cevap) VALUES (?, ?, ?, ?, ?, ?, ?)";
            jdbcTemplate.update(sql, testId, icerik, secenekA, secenekB, secenekC, secenekD, dogruCevap);

            redirectAttributes.addFlashAttribute("successMessage", "Test sorusu başarıyla eklendi.");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Test sorusu eklenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Test Sorusu Güncelleme (RequestParam ile)
    @PostMapping("/egitmen/test-soru/guncelle-params")
    public String testSoruGuncelleWithParams(@RequestParam("testSoruId") Integer testSoruId,
                                             @RequestParam("testId") Integer testId,
                                             @RequestParam("icerik") String icerik,
                                             @RequestParam("secenekA") String secenekA,
                                             @RequestParam("secenekB") String secenekB,
                                             @RequestParam("secenekC") String secenekC,
                                             @RequestParam("secenekD") String secenekD,
                                             @RequestParam("dogruCevap") String dogruCevap,
                                             HttpSession session,
                                             RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Test sorusunun eğitmene ait olup olmadığını kontrol et
            String testSoruKontrolSql = "SELECT COUNT(*) FROM test_soru ts " +
                    "JOIN test t ON ts.test_id = t.test_id " +
                    "JOIN ders d ON t.ders_id = d.ders_id " +
                    "WHERE ts.test_soru_id = ? AND d.user_id = ?";
            int count = jdbcTemplate.queryForObject(testSoruKontrolSql, Integer.class, testSoruId, userId);

            if (count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu test sorusu size ait değil veya bulunamadı!");
                return "redirect:/egitmen";
            }

            // Test'in eğitmene ait olup olmadığını kontrol et
            String testKontrolSql = "SELECT COUNT(*) FROM test t JOIN ders d ON t.ders_id = d.ders_id WHERE t.test_id = ? AND d.user_id = ?";
            count = jdbcTemplate.queryForObject(testKontrolSql, Integer.class, testId, userId);

            if (count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen test size ait değil veya bulunamadı!");
                return "redirect:/egitmen";
            }

            // Test sorusunu güncelle
            String sql = "UPDATE test_soru SET test_id = ?, icerik = ?, secenek_a = ?, secenek_b = ?, secenek_c = ?, secenek_d = ?, dogru_cevap = ? WHERE test_soru_id = ?";
            jdbcTemplate.update(sql, testId, icerik, secenekA, secenekB, secenekC, secenekD, dogruCevap, testSoruId);

            redirectAttributes.addFlashAttribute("successMessage", "Test sorusu başarıyla güncellendi.");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Test sorusu güncellenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Test Sorusu Silme (RequestParam ile)
    @GetMapping("/egitmen/test-soru/sil")
    public String testSoruSilByRequestParam(@RequestParam("id") Integer testSoruId,
                                            HttpSession session,
                                            RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Test sorusunun eğitmene ait olup olmadığını kontrol et
            String testSoruKontrolSql = "SELECT COUNT(*) FROM test_soru ts " +
                    "JOIN test t ON ts.test_id = t.test_id " +
                    "JOIN ders d ON t.ders_id = d.ders_id " +
                    "WHERE ts.test_soru_id = ? AND d.user_id = ?";
            int count = jdbcTemplate.queryForObject(testSoruKontrolSql, Integer.class, testSoruId, userId);

            if (count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu test sorusu size ait değil veya bulunamadı!");
                return "redirect:/egitmen";
            }

            // Test sorusunu sil
            String sql = "DELETE FROM test_soru WHERE test_soru_id = ?";
            jdbcTemplate.update(sql, testSoruId);

            redirectAttributes.addFlashAttribute("successMessage", "Test sorusu başarıyla silindi.");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Test sorusu silinirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // AJAX ile modülleri getirme (Test Soruları için)
    @GetMapping("/egitmen/moduller-by-ders")
    public @ResponseBody List<Map<String, Object>> getModullerByDersForTestSoru(@RequestParam("dersId") Integer dersId, HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId"); // Rol ID'sini al

        if (userId == null || rolId == null) {
            return new ArrayList<>();
        }

        try {
            String sql = "SELECT m.modul_id as modulId, m.modul_adi as modulAdi FROM modul m " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE m.ders_id = ? AND d.user_id = ?";

            return jdbcTemplate.queryForList(sql, dersId, userId);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // AJAX ile testleri getirme
    @GetMapping("/egitmen/testler-by-modul")
    public @ResponseBody List<Map<String, Object>> getTestlerByModulForTestSoru(@RequestParam("modulId") Integer modulId, HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId"); // Rol ID'sini al

        if (userId == null || rolId == null) {
            return new ArrayList<>();
        }

        try {
            String sql = "SELECT t.test_id as testId, t.test_adi as testAdi FROM test t " +
                    "JOIN modul m ON t.modul_id = m.modul_id " +
                    "JOIN ders d ON t.ders_id = d.ders_id " +
                    "WHERE t.modul_id = ? AND d.user_id = ?";

            return jdbcTemplate.queryForList(sql, modulId, userId);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // Test Ekleme
    @PostMapping("/egitmen/test/ekle")
    public String testEkle(@RequestParam("testAdi") String testAdi,
                           @RequestParam("dersId") Integer dersId,
                           @RequestParam("modulId") Integer modulId,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, dersId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse erişim yetkiniz yok veya ders bulunamadı!");
                return "redirect:/egitmen";
            }

            // Modülün eğitmene ait olup olmadığını kontrol et
            String modulKontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id WHERE m.modul_id = ? AND d.user_id = ?";
            Integer modulCount = jdbcTemplate.queryForObject(modulKontrolSql, Integer.class, modulId, userId);

            if (modulCount == null || modulCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu modüle erişim yetkiniz yok veya modül bulunamadı!");
                return "redirect:/egitmen";
            }

            // Yeni test ekle
            String sql = "INSERT INTO test (ders_id, modul_id, test_adi) VALUES (?, ?, ?)";
            jdbcTemplate.update(sql, dersId, modulId, testAdi);

            redirectAttributes.addFlashAttribute("successMessage", "Test başarıyla eklendi.");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Test eklenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Test Güncelleme
    @PostMapping("/egitmen/test/guncelle")
    public String testGuncelle(@RequestParam("testId") Integer testId,
                               @RequestParam("testAdi") String testAdi,
                               @RequestParam("dersId") Integer dersId,
                               @RequestParam("modulId") Integer modulId,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Testin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM test t JOIN ders d ON t.ders_id = d.ders_id WHERE t.test_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, testId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu teste erişim yetkiniz yok veya test bulunamadı!");
                return "redirect:/egitmen";
            }

            // Dersin eğitmene ait olup olmadığını kontrol et
            String dersKontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer dersCount = jdbcTemplate.queryForObject(dersKontrolSql, Integer.class, dersId, userId);

            if (dersCount == null || dersCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse erişim yetkiniz yok veya ders bulunamadı!");
                return "redirect:/egitmen";
            }

            // Modülün eğitmene ait olup olmadığını kontrol et
            String modulKontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id WHERE m.modul_id = ? AND d.user_id = ?";
            Integer modulCount = jdbcTemplate.queryForObject(modulKontrolSql, Integer.class, modulId, userId);

            if (modulCount == null || modulCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu modüle erişim yetkiniz yok veya modül bulunamadı!");
                return "redirect:/egitmen";
            }

            // Testi güncelle
            String sql = "UPDATE test SET ders_id = ?, modul_id = ?, test_adi = ? WHERE test_id = ?";
            jdbcTemplate.update(sql, dersId, modulId, testAdi, testId);

            redirectAttributes.addFlashAttribute("successMessage", "Test başarıyla güncellendi.");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Test güncellenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Test Silme
    @GetMapping("/egitmen/test/sil")
    public String testSil(@RequestParam("testId") Integer testId,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Testin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM test t JOIN ders d ON t.ders_id = d.ders_id WHERE t.test_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, testId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu teste erişim yetkiniz yok veya test bulunamadı!");
                return "redirect:/egitmen";
            }

            // Önce teste ait soruları sil
            String testSoruSilSql = "DELETE FROM test_soru WHERE test_id = ?";
            jdbcTemplate.update(testSoruSilSql, testId);

            // Testi sil
            String testSilSql = "DELETE FROM test WHERE test_id = ?";
            jdbcTemplate.update(testSilSql, testId);

            redirectAttributes.addFlashAttribute("successMessage", "Test ve ilişkili tüm sorular başarıyla silindi.");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Test silinirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Sınav Ekleme
    @PostMapping("/egitmen/sinav/ekle")
    public String sinavEkle(@RequestParam("dersId") Integer dersId,
                            @RequestParam(value = "aciklama", required = false) String aciklama,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, dersId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse erişim yetkiniz yok veya ders bulunamadı!");
                return "redirect:/egitmen";
            }

            // Yeni sınav ekle
            String sql = "INSERT INTO sinav (ders_id, aciklama) VALUES (?, ?)";
            jdbcTemplate.update(sql, dersId, aciklama);

            redirectAttributes.addFlashAttribute("successMessage", "Sınav başarıyla eklendi.");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sınav eklenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Sınav Güncelleme
    @PostMapping("/egitmen/sinav/guncelle")
    public String sinavGuncelle(@RequestParam("sinavId") Integer sinavId,
                                @RequestParam("dersId") Integer dersId,
                                @RequestParam(value = "aciklama", required = false) String aciklama,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Sınavın eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM sinav s JOIN ders d ON s.ders_id = d.ders_id WHERE s.sinav_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, sinavId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu sınava erişim yetkiniz yok veya sınav bulunamadı!");
                return "redirect:/egitmen";
            }

            // Dersin eğitmene ait olup olmadığını kontrol et
            String dersKontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer dersCount = jdbcTemplate.queryForObject(dersKontrolSql, Integer.class, dersId, userId);

            if (dersCount == null || dersCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse erişim yetkiniz yok veya ders bulunamadı!");
                return "redirect:/egitmen";
            }

            // Sınavı güncelle
            String sql = "UPDATE sinav SET ders_id = ?, aciklama = ? WHERE sinav_id = ?";
            jdbcTemplate.update(sql, dersId, aciklama, sinavId);

            redirectAttributes.addFlashAttribute("successMessage", "Sınav başarıyla güncellendi.");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sınav güncellenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Sınav Silme
    @GetMapping("/egitmen/sinav/sil")
    public String sinavSil(@RequestParam("sinavId") Integer sinavId,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Sınavın eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM sinav s JOIN ders d ON s.ders_id = d.ders_id WHERE s.sinav_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, sinavId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu sınava erişim yetkiniz yok veya sınav bulunamadı!");
                return "redirect:/egitmen";
            }

            // Önce sınava ait soruları sil
            String sinavSoruSilSql = "DELETE FROM sinav_soru WHERE sinav_id = ?";
            jdbcTemplate.update(sinavSoruSilSql, sinavId);

            // Sınav sonuçlarını sil
            String sinavSonucSilSql = "DELETE FROM sinav_sonuc WHERE sinav_id = ?";
            jdbcTemplate.update(sinavSonucSilSql, sinavId);

            // Sınavı sil
            String sinavSilSql = "DELETE FROM sinav WHERE sinav_id = ?";
            jdbcTemplate.update(sinavSilSql, sinavId);

            redirectAttributes.addFlashAttribute("successMessage", "Sınav ve ilişkili tüm kayıtlar başarıyla silindi.");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sınav silinirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    @GetMapping("/egitmen/ders/{dersId}")
    public String dersDetay(@PathVariable Integer dersId, HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, dersId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse erişim yetkiniz yok veya ders bulunamadı!");
                return "redirect:/egitmen";
            }

            // Ders detaylarını getir
            String dersSql = "SELECT d.ders_id, d.ders_adi, k.kategori_id, k.kategori_adi " +
                    "FROM ders d " +
                    "JOIN kategori k ON d.kategori_id = k.kategori_id " +
                    "WHERE d.ders_id = ?";

            Map<String, Object> dersRow = jdbcTemplate.queryForMap(dersSql, dersId);

            Ders ders = new Ders();
            ders.setDersId((Integer) dersRow.get("ders_id"));
            ders.setDersAdi((String) dersRow.get("ders_adi"));

            Kategori kategori = new Kategori();
            kategori.setKategoriId((Integer) dersRow.get("kategori_id"));
            kategori.setKategoriAdi((String) dersRow.get("kategori_adi"));

            ders.setKategori(kategori);

            // Kullanıcı bilgilerini getir
            String userSql = "SELECT user_id, ad, soyad, email FROM [user] WHERE user_id = ?";
            User user = jdbcTemplate.queryForObject(userSql, (rs, rowNum) -> {
                User u = new User();
                u.setUserId(rs.getInt("user_id"));
                u.setAd(rs.getString("ad"));
                u.setSoyad(rs.getString("soyad"));
                u.setEmail(rs.getString("email"));
                return u;
            }, userId);

            model.addAttribute("user", user);
            model.addAttribute("ders", ders);

            return "egitmen";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    @GetMapping("/egitmen/ders/duzenle/{dersId}")
    public String dersDuzenleForm(@PathVariable Integer dersId, HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu sayfaya erişim yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, dersId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse erişim yetkiniz yok veya ders bulunamadı!");
                return "redirect:/egitmen";
            }

            // Ders detaylarını getir
            String dersSql = "SELECT d.ders_id, d.ders_adi, d.kategori_id, k.kategori_adi " +
                    "FROM ders d " +
                    "JOIN kategori k ON d.kategori_id = k.kategori_id " +
                    "WHERE d.ders_id = ?";

            Map<String, Object> dersRow = jdbcTemplate.queryForMap(dersSql, dersId);

            Ders ders = new Ders();
            ders.setDersId((Integer) dersRow.get("ders_id"));
            ders.setDersAdi((String) dersRow.get("ders_adi"));

            Kategori kategori = new Kategori();
            kategori.setKategoriId((Integer) dersRow.get("kategori_id"));
            kategori.setKategoriAdi((String) dersRow.get("kategori_adi"));

            ders.setKategori(kategori);

            // Tüm kategorileri getir
            List<Kategori> kategoriler = jdbcTemplate.query(
                    "SELECT * FROM kategori ORDER BY kategori_id",
                    (rs, rowNum) -> {
                        Kategori k = new Kategori();
                        k.setKategoriId(rs.getInt("kategori_id"));
                        k.setKategoriAdi(rs.getString("kategori_adi"));
                        return k;
                    }
            );

            // Kullanıcı bilgilerini getir
            String userSql = "SELECT user_id, ad, soyad, email FROM [user] WHERE user_id = ?";
            User user = jdbcTemplate.queryForObject(userSql, (rs, rowNum) -> {
                User u = new User();
                u.setUserId(rs.getInt("user_id"));
                u.setAd(rs.getString("ad"));
                u.setSoyad(rs.getString("soyad"));
                u.setEmail(rs.getString("email"));
                return u;
            }, userId);

            model.addAttribute("user", user);
            model.addAttribute("ders", ders);
            model.addAttribute("kategoriler", kategoriler);
            model.addAttribute("duzenleMode", true);

            return "egitmen";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    @PostMapping("/egitmen/ders/guncelle")
    public String dersGuncelle(@ModelAttribute Ders ders, @RequestParam("kategoriId") Integer kategoriId,
                               HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, ders.getDersId(), userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu dersi düzenleme yetkiniz yok veya ders bulunamadı!");
                return "redirect:/egitmen";
            }

            // Ders bilgilerini güncelle
            jdbcTemplate.update(
                    "UPDATE ders SET ders_adi = ?, kategori_id = ? WHERE ders_id = ? AND user_id = ?",
                    ders.getDersAdi(),
                    kategoriId,
                    ders.getDersId(),
                    userId
            );

            redirectAttributes.addFlashAttribute("successMessage", "Ders bilgileri başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ders güncellenirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    @PostMapping("/egitmen/ders/ekle")
    public String dersEkle(@ModelAttribute Ders ders, @RequestParam("kategoriId") Integer kategoriId,
                           HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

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

        return "redirect:/egitmen";
    }

    @GetMapping("/egitmen/ders/sil/{dersId}")
    public String dersSil(@PathVariable Integer dersId, HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, dersId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu dersi silme yetkiniz yok veya ders bulunamadı!");
                return "redirect:/egitmen";
            }

            // İlk önce derse bağlı modülleri kontrol et
            int modulCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM modul WHERE ders_id = ?",
                    Integer.class,
                    dersId
            );

            if (modulCount > 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse bağlı modüller bulunduğu için silinemez. Önce modülleri silin.");
                return "redirect:/egitmen";
            }

            // Dersi sil
            jdbcTemplate.update("DELETE FROM ders WHERE ders_id = ? AND user_id = ?", dersId, userId);

            redirectAttributes.addFlashAttribute("successMessage", "Ders başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ders silinirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Modül İşlemleri

    @PostMapping("/egitmen/modul/ekle")
    public String modulEkle(@ModelAttribute Modul modul, @RequestParam("dersId") Integer dersId,
                            HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, dersId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse modül ekleme yetkiniz yok veya ders bulunamadı!");
                return "redirect:/egitmen";
            }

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

        return "redirect:/egitmen";
    }

    @PostMapping("/egitmen/modul/guncelle")
    public String modulGuncelle(@ModelAttribute Modul modul, @RequestParam("dersId") Integer dersId,
                                HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Modülün eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE m.modul_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, modul.getModulId(), userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu modülü düzenleme yetkiniz yok veya modül bulunamadı!");
                return "redirect:/egitmen";
            }

            // Güncellenecek dersin eğitmene ait olup olmadığını kontrol et
            String dersKontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer dersCount = jdbcTemplate.queryForObject(dersKontrolSql, Integer.class, dersId, userId);

            if (dersCount == null || dersCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçtiğiniz ders size ait değil!");
                return "redirect:/egitmen";
            }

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

        return "redirect:/egitmen";
    }

    @GetMapping("/egitmen/modul/sil/{modulId}")
    public String modulSil(@PathVariable Integer modulId, HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Modülün eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE m.modul_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, modulId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu modülü silme yetkiniz yok veya modül bulunamadı!");
                return "redirect:/egitmen";
            }

            // İlk önce modüle bağlı videoları kontrol et
            int videoCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM video WHERE modul_id = ?",
                    Integer.class,
                    modulId
            );

            if (videoCount > 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu modüle bağlı videolar bulunduğu için silinemez. Önce videoları silin.");
                return "redirect:/egitmen";
            }

            // Modülü sil
            jdbcTemplate.update("DELETE FROM modul WHERE modul_id = ?", modulId);

            redirectAttributes.addFlashAttribute("successMessage", "Modül başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Modül silinirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Derse göre modülleri getiren endpoint (select için)
    @GetMapping("/egitmen/moduller/ders/select/{dersId}")
    public String getModullerByDersForSelect(@PathVariable Integer dersId, HttpSession session, Model model) {
        try {
            System.out.println("getModullerByDersForSelect çağrıldı: dersId=" + dersId);
            Integer userId = (Integer) session.getAttribute("userId");

            if (userId == null) {
                System.out.println("Kullanıcı oturumu bulunamadı");
                return "<option value=\"\">Oturum Hatası</option>";
            }

            // Derse ait modülleri getir
            System.out.println("Modüller sorgulanıyor: dersId=" + dersId);
            List<Modul> moduller = jdbcTemplate.query(
                    "SELECT modul_id, modul_adi FROM modul WHERE ders_id = ? ORDER BY modul_adi",
                    (rs, rowNum) -> {
                        Modul modul = new Modul();
                        modul.setModulId(rs.getInt("modul_id"));
                        modul.setModulAdi(rs.getString("modul_adi"));
                        return modul;
                    },
                    dersId
            );

            System.out.println("Bulunan modül sayısı: " + moduller.size());

            StringBuilder options = new StringBuilder();
            options.append("<option value=\"\">Modül Seçiniz</option>");

            for (Modul modul : moduller) {
                options.append("<option value=\"").append(modul.getModulId()).append("\">");
                options.append(modul.getModulAdi()).append("</option>");
                System.out.println("Modül eklendi: " + modul.getModulId() + " - " + modul.getModulAdi());
            }

            return options.toString();
        } catch (Exception e) {
            System.err.println("Modülleri getirirken hata: " + e.getMessage());
            e.printStackTrace();
            return "<option value=\"\">Hata: " + e.getMessage() + "</option>";
        }
    }

    // Derse göre modülleri JSON formatında getiren endpoint
    @GetMapping("/egitmen/moduller/ders/{dersId}")
    @org.springframework.web.bind.annotation.ResponseBody
    public List<Map<String, Object>> getModullerByDers(@PathVariable Integer dersId, HttpSession session) {
        try {
            System.out.println("getModullerByDers çağrıldı: dersId=" + dersId);
            Integer userId = (Integer) session.getAttribute("userId");

            if (userId == null) {
                System.out.println("Kullanıcı oturumu bulunamadı");
                return new ArrayList<>();
            }

            // Derse ait modülleri getir
            System.out.println("Modüller sorgulanıyor (JSON): dersId=" + dersId);
            List<Map<String, Object>> moduller = new ArrayList<>();

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT modul_id, modul_adi FROM modul WHERE ders_id = ? ORDER BY modul_adi",
                    dersId
            );

            for (Map<String, Object> row : rows) {
                Map<String, Object> modul = new HashMap<>();
                modul.put("modulId", row.get("modul_id"));
                modul.put("modulAdi", row.get("modul_adi"));
                moduller.add(modul);
                System.out.println("Modül eklendi (JSON): " + row.get("modul_id") + " - " + row.get("modul_adi"));
            }

            System.out.println("Bulunan modül sayısı (JSON): " + moduller.size());
            return moduller;
        } catch (Exception e) {
            System.err.println("Modülleri JSON olarak getirirken hata: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // Modüle göre videoları JSON formatında getiren endpoint
    @GetMapping("/egitmen/videolar/modul/{modulId}")
    @org.springframework.web.bind.annotation.ResponseBody
    public List<Map<String, Object>> getVideolarByModul(@PathVariable Integer modulId, HttpSession session) {
        try {
            System.out.println("getVideolarByModul çağrıldı: modulId=" + modulId);
            Integer userId = (Integer) session.getAttribute("userId");

            if (userId == null) {
                System.out.println("Kullanıcı oturumu bulunamadı");
                return new ArrayList<>();
            }

            // Modülün eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE m.modul_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, modulId, userId);

            if (count == null || count == 0) {
                System.out.println("Modül eğitmene ait değil veya bulunamadı");
                return new ArrayList<>();
            }

            // Modüle ait videoları getir
            System.out.println("Videolar sorgulanıyor (JSON): modulId=" + modulId);
            List<Map<String, Object>> videolar = new ArrayList<>();

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT video_id, video_adi FROM video WHERE modul_id = ? ORDER BY video_adi",
                    modulId
            );

            for (Map<String, Object> row : rows) {
                Map<String, Object> video = new HashMap<>();
                video.put("videoId", row.get("video_id"));
                video.put("videoAdi", row.get("video_adi"));
                videolar.add(video);
                System.out.println("Video eklendi (JSON): " + row.get("video_id") + " - " + row.get("video_adi"));
            }

            System.out.println("Bulunan video sayısı (JSON): " + videolar.size());
            return videolar;
        } catch (Exception e) {
            System.err.println("Videoları JSON olarak getirirken hata: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // Video ekleme
    @PostMapping("/egitmen/video/ekle")
    public String videoEkle(@ModelAttribute Video video,
                            @RequestParam("modulId") Integer modulId,
                            @RequestParam("dersId") Integer dersId,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Modülün eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE m.modul_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, modulId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen modül size ait değil!");
                return "redirect:/egitmen";
            }

            // Dersin eğitmene ait olup olmadığını kontrol et
            String dersKontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer dersCount = jdbcTemplate.queryForObject(dersKontrolSql, Integer.class, dersId, userId);

            if (dersCount == null || dersCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen ders size ait değil!");
                return "redirect:/egitmen";
            }

            // Video ekle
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

        return "redirect:/egitmen";
    }

    // Video güncelleme
    @PostMapping("/egitmen/video/guncelle")
    public String videoGuncelle(@ModelAttribute Video video,
                                @RequestParam("modulId") Integer modulId,
                                @RequestParam("dersId") Integer dersId,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Videonun eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM video v " +
                    "JOIN modul m ON v.modul_id = m.modul_id " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE v.video_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, video.getVideoId(), userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu videoyu düzenleme yetkiniz yok veya video bulunamadı!");
                return "redirect:/egitmen";
            }

            // Güncellenecek modülün eğitmene ait olup olmadığını kontrol et
            String modulKontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE m.modul_id = ? AND d.user_id = ?";
            Integer modulCount = jdbcTemplate.queryForObject(modulKontrolSql, Integer.class, modulId, userId);

            if (modulCount == null || modulCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen modül size ait değil!");
                return "redirect:/egitmen";
            }

            // Güncellenecek dersin eğitmene ait olup olmadığını kontrol et
            String dersKontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer dersCount = jdbcTemplate.queryForObject(dersKontrolSql, Integer.class, dersId, userId);

            if (dersCount == null || dersCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen ders size ait değil!");
                return "redirect:/egitmen";
            }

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

        return "redirect:/egitmen";
    }

    // Video silme
    @GetMapping("/egitmen/video/sil/{videoId}")
    public String videoSil(@PathVariable Integer videoId, HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Videonun eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM video v " +
                    "JOIN modul m ON v.modul_id = m.modul_id " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE v.video_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, videoId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu videoyu silme yetkiniz yok veya video bulunamadı!");
                return "redirect:/egitmen";
            }

            // Videoya ait soruları kontrol et
            int soruCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM soru WHERE video_id = ?",
                    Integer.class,
                    videoId
            );

            if (soruCount > 0) {
                // Önce videoya ait soruları sil
                jdbcTemplate.update("DELETE FROM soru WHERE video_id = ?", videoId);
            }

            // Videoyu sil
            jdbcTemplate.update("DELETE FROM video WHERE video_id = ?", videoId);

            redirectAttributes.addFlashAttribute("successMessage", "Video başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Video silinirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Soru ekleme
    @PostMapping("/egitmen/soru/ekle")
    public String soruEkle(@ModelAttribute Soru soru,
                           @RequestParam("videoId") Integer videoId,
                           @RequestParam("modulId") Integer modulId,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Videonun eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM video v " +
                    "JOIN modul m ON v.modul_id = m.modul_id " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE v.video_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, videoId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen video size ait değil!");
                return "redirect:/egitmen";
            }

            // Modülün eğitmenin dersine ait olup olmadığını kontrol et
            String modulKontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE m.modul_id = ? AND d.user_id = ?";
            Integer modulCount = jdbcTemplate.queryForObject(modulKontrolSql, Integer.class, modulId, userId);

            if (modulCount == null || modulCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen modül size ait değil!");
                return "redirect:/egitmen";
            }

            // Soru ekle
            jdbcTemplate.update(
                    "INSERT INTO soru (icerik, secenek_a, secenek_b, secenek_c, secenek_d, dogru_cevap, video_id, modul_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    soru.getIcerik(),
                    soru.getSecenekA(),
                    soru.getSecenekB(),
                    soru.getSecenekC(),
                    soru.getSecenekD(),
                    soru.getDogruCevap(),
                    videoId,
                    modulId
            );

            redirectAttributes.addFlashAttribute("successMessage", "Soru başarıyla eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Soru eklenirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Soru güncelleme
    @PostMapping("/egitmen/soru/guncelle")
    public String soruGuncelle(@ModelAttribute Soru soru,
                               @RequestParam("videoId") Integer videoId,
                               @RequestParam("modulId") Integer modulId,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Sorunun eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM soru s " +
                    "JOIN video v ON s.video_id = v.video_id " +
                    "JOIN modul m ON v.modul_id = m.modul_id " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE s.soru_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, soru.getSoruId(), userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu soruyu düzenleme yetkiniz yok veya soru bulunamadı!");
                return "redirect:/egitmen";
            }

            // Güncellenecek videonun eğitmene ait olup olmadığını kontrol et
            String videoKontrolSql = "SELECT COUNT(*) FROM video v " +
                    "JOIN modul m ON v.modul_id = m.modul_id " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE v.video_id = ? AND d.user_id = ?";
            Integer videoCount = jdbcTemplate.queryForObject(videoKontrolSql, Integer.class, videoId, userId);

            if (videoCount == null || videoCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen video size ait değil!");
                return "redirect:/egitmen";
            }

            // Güncellenecek modülün eğitmene ait olup olmadığını kontrol et
            String modulKontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE m.modul_id = ? AND d.user_id = ?";
            Integer modulCount = jdbcTemplate.queryForObject(modulKontrolSql, Integer.class, modulId, userId);

            if (modulCount == null || modulCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen modül size ait değil!");
                return "redirect:/egitmen";
            }

            // Soru bilgilerini güncelle
            jdbcTemplate.update(
                    "UPDATE soru SET icerik = ?, secenek_a = ?, secenek_b = ?, secenek_c = ?, secenek_d = ?, dogru_cevap = ?, video_id = ?, modul_id = ? WHERE soru_id = ?",
                    soru.getIcerik(),
                    soru.getSecenekA(),
                    soru.getSecenekB(),
                    soru.getSecenekC(),
                    soru.getSecenekD(),
                    soru.getDogruCevap(),
                    videoId,
                    modulId,
                    soru.getSoruId()
            );

            redirectAttributes.addFlashAttribute("successMessage", "Soru bilgileri başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Soru güncellenirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Soru silme
    @GetMapping("/egitmen/soru/sil/{soruId}")
    public String soruSil(@PathVariable Integer soruId, HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Sorunun eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM soru s " +
                    "JOIN video v ON s.video_id = v.video_id " +
                    "JOIN modul m ON v.modul_id = m.modul_id " +
                    "JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE s.soru_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, soruId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu soruyu silme yetkiniz yok veya soru bulunamadı!");
                return "redirect:/egitmen";
            }

            // Soruyu sil
            jdbcTemplate.update("DELETE FROM soru WHERE soru_id = ?", soruId);

            redirectAttributes.addFlashAttribute("successMessage", "Soru başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Soru silinirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Derse göre testleri JSON formatında getiren endpoint
    @GetMapping("/egitmen/testler/ders/{dersId}")
    @org.springframework.web.bind.annotation.ResponseBody
    public List<Map<String, Object>> getTestlerByDers(@PathVariable Integer dersId, HttpSession session) {
        try {
            System.out.println("getTestlerByDers çağrıldı: dersId=" + dersId);
            Integer userId = (Integer) session.getAttribute("userId");

            if (userId == null) {
                System.out.println("Kullanıcı oturumu bulunamadı");
                return new ArrayList<>();
            }

            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, dersId, userId);

            if (count == null || count == 0) {
                System.out.println("Ders eğitmene ait değil veya bulunamadı");
                return new ArrayList<>();
            }

            // Derse ait testleri getir
            System.out.println("Testler sorgulanıyor (JSON): dersId=" + dersId);
            List<Map<String, Object>> testler = new ArrayList<>();

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT test_id, test_adi FROM test WHERE ders_id = ? ORDER BY test_adi",
                    dersId
            );

            for (Map<String, Object> row : rows) {
                Map<String, Object> test = new HashMap<>();
                test.put("testId", row.get("test_id"));
                test.put("testAdi", row.get("test_adi"));
                testler.add(test);
                System.out.println("Test eklendi (JSON): " + row.get("test_id") + " - " + row.get("test_adi"));
            }

            System.out.println("Bulunan test sayısı (JSON): " + testler.size());
            return testler;
        } catch (Exception e) {
            System.err.println("Testleri JSON olarak getirirken hata: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // Modüle göre testleri JSON formatında getiren endpoint
    @GetMapping("/egitmen/testler/modul/{modulId}")
    @org.springframework.web.bind.annotation.ResponseBody
    public List<Map<String, Object>> getTestlerByModul(@PathVariable Integer modulId, HttpSession session) {
        try {
            System.out.println("getTestlerByModul çağrıldı: modulId=" + modulId);
            Integer userId = (Integer) session.getAttribute("userId");

            if (userId == null) {
                System.out.println("Kullanıcı oturumu bulunamadı");
                return new ArrayList<>();
            }

            // Modülün eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM modul m JOIN ders d ON m.ders_id = d.ders_id " +
                    "WHERE m.modul_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, modulId, userId);

            if (count == null || count == 0) {
                System.out.println("Modül eğitmene ait değil veya bulunamadı");
                return new ArrayList<>();
            }

            // Modüle ait testleri getir
            System.out.println("Testler sorgulanıyor (JSON): modulId=" + modulId);
            List<Map<String, Object>> testler = new ArrayList<>();

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT test_id, test_adi FROM test WHERE modul_id = ? ORDER BY test_adi",
                    modulId
            );

            for (Map<String, Object> row : rows) {
                Map<String, Object> test = new HashMap<>();
                test.put("testId", row.get("test_id"));
                test.put("testAdi", row.get("test_adi"));
                testler.add(test);
                System.out.println("Test eklendi (JSON): " + row.get("test_id") + " - " + row.get("test_adi"));
            }

            System.out.println("Bulunan test sayısı (JSON): " + testler.size());
            return testler;
        } catch (Exception e) {
            System.err.println("Testleri JSON olarak getirirken hata: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // Test soru ekleme
    @PostMapping("/egitmen/test-soru/ekle")
    public String testSoruEkle(@ModelAttribute TestSoru testSoru,
                               @RequestParam("testId") Integer testId,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Testin eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM test t " +
                    "JOIN ders d ON t.ders_id = d.ders_id " +
                    "WHERE t.test_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, testId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen test size ait değil!");
                return "redirect:/egitmen";
            }

            // Test soru ekle
            jdbcTemplate.update(
                    "INSERT INTO test_soru (test_id, icerik, secenek_a, secenek_b, secenek_c, secenek_d, dogru_cevap) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    testId,
                    testSoru.getIcerik(),
                    testSoru.getSecenekA(),
                    testSoru.getSecenekB(),
                    testSoru.getSecenekC(),
                    testSoru.getSecenekD(),
                    testSoru.getDogruCevap()
            );

            redirectAttributes.addFlashAttribute("successMessage", "Test sorusu başarıyla eklendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Test sorusu eklenirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Test soru güncelleme
    @PostMapping("/egitmen/test-soru/guncelle")
    public String testSoruGuncelle(@ModelAttribute TestSoru testSoru,
                                   @RequestParam("testId") Integer testId,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Test sorunun eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM test_soru ts " +
                    "JOIN test t ON ts.test_id = t.test_id " +
                    "JOIN ders d ON t.ders_id = d.ders_id " +
                    "WHERE ts.test_soru_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, testSoru.getTestSoruId(), userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu test sorusunu düzenleme yetkiniz yok veya soru bulunamadı!");
                return "redirect:/egitmen";
            }

            // Güncellenecek testin eğitmene ait olup olmadığını kontrol et
            String testKontrolSql = "SELECT COUNT(*) FROM test t " +
                    "JOIN ders d ON t.ders_id = d.ders_id " +
                    "WHERE t.test_id = ? AND d.user_id = ?";
            Integer testCount = jdbcTemplate.queryForObject(testKontrolSql, Integer.class, testId, userId);

            if (testCount == null || testCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen test size ait değil!");
                return "redirect:/egitmen";
            }

            // Test soru bilgilerini güncelle
            jdbcTemplate.update(
                    "UPDATE test_soru SET test_id = ?, icerik = ?, secenek_a = ?, secenek_b = ?, secenek_c = ?, secenek_d = ?, dogru_cevap = ? WHERE test_soru_id = ?",
                    testId,
                    testSoru.getIcerik(),
                    testSoru.getSecenekA(),
                    testSoru.getSecenekB(),
                    testSoru.getSecenekC(),
                    testSoru.getSecenekD(),
                    testSoru.getDogruCevap(),
                    testSoru.getTestSoruId()
            );

            redirectAttributes.addFlashAttribute("successMessage", "Test sorusu bilgileri başarıyla güncellendi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Test sorusu güncellenirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Test soru silme
    @GetMapping("/egitmen/test-soru/sil/{testSoruId}")
    public String testSoruSil(@PathVariable Integer testSoruId, HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Test sorunun eğitmenin dersine ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM test_soru ts " +
                    "JOIN test t ON ts.test_id = t.test_id " +
                    "JOIN ders d ON t.ders_id = d.ders_id " +
                    "WHERE ts.test_soru_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, testSoruId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu test sorusunu silme yetkiniz yok veya soru bulunamadı!");
                return "redirect:/egitmen";
            }

            // Test soruyu sil
            jdbcTemplate.update("DELETE FROM test_soru WHERE test_soru_id = ?", testSoruId);

            redirectAttributes.addFlashAttribute("successMessage", "Test sorusu başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Test sorusu silinirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Sınav Soruları için CRUD işlemleri

    // Sınav Sorusu Ekleme
    @PostMapping("/egitmen/sinav-soru/ekle")
    public String sinavSoruEkle(@RequestParam("sinavId") Integer sinavId,
                                @RequestParam("icerik") String icerik,
                                @RequestParam("secenekA") String secenekA,
                                @RequestParam("secenekB") String secenekB,
                                @RequestParam("secenekC") String secenekC,
                                @RequestParam("secenekD") String secenekD,
                                @RequestParam("dogruCevap") String dogruCevap,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Sınavın eğitmene ait olup olmadığını kontrol et
            String sinavKontrolSql = "SELECT COUNT(*) FROM sinav s JOIN ders d ON s.ders_id = d.ders_id WHERE s.sinav_id = ? AND d.user_id = ?";
            int count = jdbcTemplate.queryForObject(sinavKontrolSql, Integer.class, sinavId, userId);

            if (count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu sınav size ait değil veya bulunamadı!");
                return "redirect:/egitmen";
            }

            // Sınav sorusunu ekle
            SinavSoru sinavSoru = new SinavSoru();
            Sinav sinav = new Sinav();
            sinav.setSinavId(sinavId);
            sinavSoru.setSinav(sinav);
            sinavSoru.setIcerik(icerik);
            sinavSoru.setSecenekA(secenekA);
            sinavSoru.setSecenekB(secenekB);
            sinavSoru.setSecenekC(secenekC);
            sinavSoru.setSecenekD(secenekD);
            sinavSoru.setDogruCevap(dogruCevap);

            sinavSoruRepository.save(sinavSoru);

            redirectAttributes.addFlashAttribute("successMessage", "Sınav sorusu başarıyla eklendi.");
            return "redirect:/egitmen";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sınav sorusu eklenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Sınav Sorusu Güncelleme
    @PostMapping("/egitmen/sinav-soru/guncelle")
    public String sinavSoruGuncelle(@RequestParam("sinavSoruId") Integer sinavSoruId,
                                    @RequestParam("sinavId") Integer sinavId,
                                    @RequestParam("icerik") String icerik,
                                    @RequestParam("secenekA") String secenekA,
                                    @RequestParam("secenekB") String secenekB,
                                    @RequestParam("secenekC") String secenekC,
                                    @RequestParam("secenekD") String secenekD,
                                    @RequestParam("dogruCevap") String dogruCevap,
                                    HttpSession session,
                                    RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Sınav sorusunun eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM sinav_soru ss " +
                    "JOIN sinav s ON ss.sinav_id = s.sinav_id " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE ss.sinav_soru_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, sinavSoruId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu sınav sorusunu düzenleme yetkiniz yok veya soru bulunamadı!");
                return "redirect:/egitmen";
            }

            // Güncellenecek sınavın eğitmene ait olup olmadığını kontrol et
            String sinavKontrolSql = "SELECT COUNT(*) FROM sinav s " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE s.sinav_id = ? AND d.user_id = ?";
            Integer sinavCount = jdbcTemplate.queryForObject(sinavKontrolSql, Integer.class, sinavId, userId);

            if (sinavCount == null || sinavCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen sınav size ait değil!");
                return "redirect:/egitmen";
            }

            // Sınav sorusunu repository ile güncelle
            SinavSoru sinavSoru = sinavSoruRepository.findById(sinavSoruId)
                    .orElseThrow(() -> new RuntimeException("Sınav sorusu bulunamadı"));

            Sinav sinav = new Sinav();
            sinav.setSinavId(sinavId);
            sinavSoru.setSinav(sinav);
            sinavSoru.setIcerik(icerik);
            sinavSoru.setSecenekA(secenekA);
            sinavSoru.setSecenekB(secenekB);
            sinavSoru.setSecenekC(secenekC);
            sinavSoru.setSecenekD(secenekD);
            sinavSoru.setDogruCevap(dogruCevap);

            sinavSoruRepository.save(sinavSoru);

            redirectAttributes.addFlashAttribute("successMessage", "Sınav sorusu başarıyla güncellendi.");
            return "redirect:/egitmen";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sınav sorusu güncellenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Sınav Sorusu Silme
    @GetMapping("/egitmen/sinav-soru/sil/{sinavSoruId}")
    public String sinavSoruSil(@PathVariable Integer sinavSoruId, HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlemi yapmaya yetkiniz yok!");
            return "redirect:/login?error";
        }

        try {
            // Sınav sorusunun eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM sinav_soru ss " +
                    "JOIN sinav s ON ss.sinav_id = s.sinav_id " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE ss.sinav_soru_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, sinavSoruId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu sınav sorusunu silme yetkiniz yok veya soru bulunamadı!");
                return "redirect:/egitmen";
            }

            // Sınav sorusunu sil
            sinavSoruRepository.deleteById(sinavSoruId);

            redirectAttributes.addFlashAttribute("successMessage", "Sınav sorusu başarıyla silindi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sınav sorusu silinirken bir hata oluştu: " + e.getMessage());
        }

        return "redirect:/egitmen";
    }

    // Öğrencileri getir (ödev teslimi eklemek için)
    @GetMapping("/egitmen/ogrenciler")
    @ResponseBody
    public List<Map<String, Object>> getOgrenciler(HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 3) {
            return new ArrayList<>();
        }
        
        String sql = "SELECT user_id, ad, soyad FROM [user] WHERE rol_id = 2 ORDER BY ad, soyad";
        return jdbcTemplate.queryForList(sql);
    }
    
    // Derse göre ödevleri getir
    @GetMapping("/egitmen/odevler/ders/{dersId}")
    @ResponseBody
    public List<Map<String, Object>> getOdevlerByDers(@PathVariable Integer dersId, HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        
        if (userId == null) {
            return new ArrayList<>();
        }
        
        String sql = "SELECT o.odev_id, o.aciklama FROM odev o " +
                "JOIN ders d ON o.ders_id = d.ders_id " +
                "WHERE d.ders_id = ? AND d.user_id = ? " +
                "ORDER BY o.odev_id";
        
        return jdbcTemplate.queryForList(sql, dersId, userId);
    }
    
    // Ödev teslim detayları
    @GetMapping("/egitmen/odev-teslim/detay/{teslimId}")
    @ResponseBody
    public Map<String, Object> odevTeslimDetay(@PathVariable Integer teslimId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 3) {
            response.put("success", false);
            response.put("message", "Bu işlem için yetkiniz yok!");
            return response;
        }
        
        try {
            // Ödev tesliminin eğitmene ait bir ödeve ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odev_teslim ot " +
                    "JOIN odev o ON ot.odev_id = o.odev_id " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE ot.teslim_id = ? AND d.user_id = ?";
            
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, teslimId, userId);
            
            if (count == null || count == 0) {
                response.put("success", false);
                response.put("message", "Bu ödev teslimine erişim yetkiniz yok!");
                return response;
            }
            
            // Ödev teslim detaylarını getir
            String detaySql = "SELECT ot.teslim_id, ot.dosya_url, ot.teslim_tarihi, " +
                    "o.odev_id, o.aciklama AS odev_adi, o.aciklama AS odev_aciklama, o.son_teslim_tarihi, " +
                    "u.user_id, u.ad, u.soyad, u.email, " +
                    "d.ders_id, d.ders_adi " +
                    "FROM odev_teslim ot " +
                    "JOIN odev o ON ot.odev_id = o.odev_id " +
                    "JOIN [user] u ON ot.user_id = u.user_id " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE ot.teslim_id = ?";
            
            Map<String, Object> detay = jdbcTemplate.queryForMap(detaySql, teslimId);
            
            response.put("success", true);
            response.put("teslimId", detay.get("teslim_id"));
            response.put("dosyaUrl", detay.get("dosya_url"));
            response.put("teslimTarihi", detay.get("teslim_tarihi"));
            response.put("odevId", detay.get("odev_id"));
            response.put("odevAdi", detay.get("odev_adi"));
            response.put("odevAciklama", detay.get("odev_aciklama"));
            response.put("sonTeslimTarihi", detay.get("son_teslim_tarihi"));
            response.put("userId", detay.get("user_id"));
            response.put("ogrenciAd", detay.get("ad"));
            response.put("ogrenciSoyad", detay.get("soyad"));
            response.put("ogrenciEmail", detay.get("email"));
            response.put("dersId", detay.get("ders_id"));
            response.put("dersAdi", detay.get("ders_adi"));
            
            return response;
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Ödev teslim detayları yüklenirken bir hata oluştu: " + e.getMessage());
            return response;
        }
    }
    
    // Yeni ödev teslimi ekleme
    @PostMapping("/egitmen/odev-teslim/ekle")
    public String odevTeslimEkle(@RequestParam("odevId") Integer odevId,
                               @RequestParam("ogrenciId") Integer ogrenciId,
                               @RequestParam("dosyaUrl") String dosyaUrl,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }
        
        try {
            // Ödevin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odev o " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE o.odev_id = ? AND d.user_id = ?";
            
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, odevId, userId);
            
            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu ödeve ödev teslimi ekleme yetkiniz yok!");
                return "redirect:/egitmen";
            }
            
            // Ödev ve öğrenci nesnelerini al
            Optional<Odev> odevOptional = odevRepository.findById(odevId);
            Optional<User> userOptional = Optional.ofNullable(jdbcTemplate.queryForObject(
                    "SELECT * FROM [user] WHERE user_id = ?",
                    (rs, rowNum) -> {
                        User user = new User();
                        user.setUserId(rs.getInt("user_id"));
                        user.setAd(rs.getString("ad"));
                        user.setSoyad(rs.getString("soyad"));
                        user.setEmail(rs.getString("email"));
                        return user;
                    },
                    ogrenciId
            ));
            
            if (odevOptional.isEmpty() || userOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Ödev veya öğrenci bulunamadı!");
                return "redirect:/egitmen";
            }
            
            // Yeni ödev teslimi oluştur
            OdevTeslim odevTeslim = new OdevTeslim();
            odevTeslim.setOdev(odevOptional.get());
            odevTeslim.setUser(userOptional.get());
            odevTeslim.setDosyaUrl(dosyaUrl);
            odevTeslim.setTeslimTarihi(LocalDateTime.now());
            
            // Ödev teslimini kaydet
            odevTeslimRepository.save(odevTeslim);
            
            redirectAttributes.addFlashAttribute("successMessage", "Ödev teslimi başarıyla eklendi.");
            return "redirect:/egitmen";
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ödev teslimi eklenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }
    
    // Ödev teslimi güncelleme
    @PostMapping("/egitmen/odev-teslim/guncelle")
    public String odevTeslimGuncelle(@RequestParam("teslimId") Integer teslimId,
                                   @RequestParam("dosyaUrl") String dosyaUrl,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }
        
        try {
            // Ödev tesliminin eğitmene ait bir ödeve ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odev_teslim ot " +
                    "JOIN odev o ON ot.odev_id = o.odev_id " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE ot.teslim_id = ? AND d.user_id = ?";
            
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, teslimId, userId);
            
            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu ödev teslimini güncelleme yetkiniz yok!");
                return "redirect:/egitmen";
            }
            
            // Ödev teslimini getir
            Optional<OdevTeslim> odevTeslimOptional = odevTeslimRepository.findById(teslimId);
            
            if (odevTeslimOptional.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Ödev teslimi bulunamadı!");
                return "redirect:/egitmen";
            }
            
            // Ödev teslimini güncelle
            OdevTeslim odevTeslim = odevTeslimOptional.get();
            odevTeslim.setDosyaUrl(dosyaUrl);
            
            // Ödev teslimini kaydet
            odevTeslimRepository.save(odevTeslim);
            
            redirectAttributes.addFlashAttribute("successMessage", "Ödev teslimi başarıyla güncellendi.");
            return "redirect:/egitmen";
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ödev teslimi güncellenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }
    
    // Ödev teslimi silme
    @GetMapping("/egitmen/odev-teslim/sil")
    public String odevTeslimSil(@RequestParam("teslimId") Integer teslimId,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }
        
        try {
            // Ödev tesliminin eğitmene ait bir ödeve ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odev_teslim ot " +
                    "JOIN odev o ON ot.odev_id = o.odev_id " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE ot.teslim_id = ? AND d.user_id = ?";
            
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, teslimId, userId);
            
            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu ödev teslimini silme yetkiniz yok!");
                return "redirect:/egitmen";
            }
            
            // Ödev teslimini sil
            odevTeslimRepository.deleteById(teslimId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Ödev teslimi başarıyla silindi.");
            return "redirect:/egitmen";
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ödev teslimi silinirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }
    
    // Sınavlara göre filtreleme için AJAX endpoint
    @GetMapping("/egitmen/sinavlar/ders/{dersId}")
    @ResponseBody
    public List<Map<String, Object>> getSinavlarByDers(@PathVariable Integer dersId, HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            return new ArrayList<>();
        }

        String sql = "SELECT s.sinav_id, s.aciklama FROM sinav s " +
                "JOIN ders d ON s.ders_id = d.ders_id " +
                "WHERE s.ders_id = ? AND d.user_id = ?";

        return jdbcTemplate.queryForList(sql, dersId, userId);
    }

    // Sınav Sonuçları için CRUD işlemleri

    // Sınav Sonucu Ekleme
    @PostMapping("/egitmen/sinav-sonuc/ekle")
    public String sinavSonucEkle(@RequestParam("sinavId") Integer sinavId,
                                 @RequestParam("userId") Integer ogrenciId,
                                 @RequestParam("puan") BigDecimal puan,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Sınavın eğitmene ait olup olmadığını kontrol et
            String sinavKontrolSql = "SELECT COUNT(*) FROM sinav s JOIN ders d ON s.ders_id = d.ders_id WHERE s.sinav_id = ? AND d.user_id = ?";
            int count = jdbcTemplate.queryForObject(sinavKontrolSql, Integer.class, sinavId, userId);

            if (count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu sınav size ait değil veya bulunamadı!");
                return "redirect:/egitmen";
            }

            // Öğrencinin var olup olmadığını kontrol et
            String ogrenciKontrolSql = "SELECT COUNT(*) FROM [user] WHERE user_id = ? AND rol_id = 2";
            int ogrenciCount = jdbcTemplate.queryForObject(ogrenciKontrolSql, Integer.class, ogrenciId);

            if (ogrenciCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Geçerli bir öğrenci seçmelisiniz!");
                return "redirect:/egitmen";
            }

            // Sınav sonucunu ekle
            SinavSonuc sinavSonuc = new SinavSonuc();

            Sinav sinav = new Sinav();
            sinav.setSinavId(sinavId);
            sinavSonuc.setSinav(sinav);

            User ogrenci = new User();
            ogrenci.setUserId(ogrenciId);
            sinavSonuc.setUser(ogrenci);

            sinavSonuc.setPuan(puan);

            sinavSonucRepository.save(sinavSonuc);

            redirectAttributes.addFlashAttribute("successMessage", "Sınav sonucu başarıyla eklendi.");
            return "redirect:/egitmen";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sınav sonucu eklenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Sınav Sonucu Güncelleme
    @PostMapping("/egitmen/sinav-sonuc/guncelle")
    public String sinavSonucGuncelle(@RequestParam("sinavSonucId") Integer sinavSonucId,
                                     @RequestParam("sinavId") Integer sinavId,
                                     @RequestParam("userId") Integer ogrenciId,
                                     @RequestParam("puan") BigDecimal puan,
                                     HttpSession session,
                                     RedirectAttributes redirectAttributes) {

        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Sınav sonucunun eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM sinav_sonuc ss " +
                    "JOIN sinav s ON ss.sinav_id = s.sinav_id " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE ss.sinav_sonuc_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, sinavSonucId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu sınav sonucunu düzenleme yetkiniz yok veya sonuç bulunamadı!");
                return "redirect:/egitmen";
            }

            // Güncellenecek sınavın eğitmene ait olup olmadığını kontrol et
            String sinavKontrolSql = "SELECT COUNT(*) FROM sinav s " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE s.sinav_id = ? AND d.user_id = ?";
            Integer sinavCount = jdbcTemplate.queryForObject(sinavKontrolSql, Integer.class, sinavId, userId);

            if (sinavCount == null || sinavCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Seçilen sınav size ait değil!");
                return "redirect:/egitmen";
            }

            // Öğrencinin var olup olmadığını kontrol et
            String ogrenciKontrolSql = "SELECT COUNT(*) FROM [user] WHERE user_id = ? AND rol_id = 2";
            int ogrenciCount = jdbcTemplate.queryForObject(ogrenciKontrolSql, Integer.class, ogrenciId);

            if (ogrenciCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Geçerli bir öğrenci seçmelisiniz!");
                return "redirect:/egitmen";
            }

            // Sınav sonucunu repository ile güncelle
            SinavSonuc sinavSonuc = sinavSonucRepository.findById(sinavSonucId)
                    .orElseThrow(() -> new RuntimeException("Sınav sonucu bulunamadı"));

            Sinav sinav = new Sinav();
            sinav.setSinavId(sinavId);
            sinavSonuc.setSinav(sinav);

            User ogrenci = new User();
            ogrenci.setUserId(ogrenciId);
            sinavSonuc.setUser(ogrenci);

            sinavSonuc.setPuan(puan);

            sinavSonucRepository.save(sinavSonuc);

            redirectAttributes.addFlashAttribute("successMessage", "Sınav sonucu başarıyla güncellendi.");
            return "redirect:/egitmen";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sınav sonucu güncellenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Sınav Sonucu Silme
    @GetMapping("/egitmen/sinav-sonuc/sil/{sinavSonucId}")
    public String sinavSonucSil(@PathVariable Integer sinavSonucId, HttpSession session, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");

        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }

        try {
            // Sınav sonucunun eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM sinav_sonuc ss " +
                    "JOIN sinav s ON ss.sinav_id = s.sinav_id " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE ss.sinav_sonuc_id = ? AND d.user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, sinavSonucId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu sınav sonucunu silme yetkiniz yok veya sonuç bulunamadı!");
                return "redirect:/egitmen";
            }

            // Sınav sonucunu sil
            sinavSonucRepository.deleteById(sinavSonucId);

            redirectAttributes.addFlashAttribute("successMessage", "Sınav sonucu başarıyla silindi!");
            return "redirect:/egitmen";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sınav sonucu silinirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Ödev Ekleme
    @PostMapping("/egitmen/odev/ekle")
    public String odevEkle(@RequestParam("dersId") Integer dersId,
                           @RequestParam("aciklama") String aciklama,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için giriş yapmalısınız!");
            return "redirect:/login";
        }

        try {
            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, dersId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse ödev ekleme yetkiniz yok!");
                return "redirect:/egitmen";
            }

            // Ödev nesnesini oluştur
            Odev odev = new Odev();
            Ders ders = new Ders();
            ders.setDersId(dersId);
            odev.setDers(ders);
            odev.setAciklama(aciklama);
            
            // Eğitmeni (user) ayarla
            User user = new User();
            user.setUserId(userId);
            odev.setUser(user);

            // Ödev ekle
            odevRepository.save(odev);

            redirectAttributes.addFlashAttribute("successMessage", "Ödev başarıyla eklendi!");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ödev eklenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Ödev Güncelleme
    @PostMapping("/egitmen/odev/guncelle")
    public String odevGuncelle(@RequestParam("odevId") Integer odevId,
                               @RequestParam("dersId") Integer dersId,
                               @RequestParam("aciklama") String aciklama,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için giriş yapmalısınız!");
            return "redirect:/login";
        }

        try {
            // Ödevin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odev o " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE o.odev_id = ? AND d.user_id = ?";

            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, odevId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu ödevi güncelleme yetkiniz yok!");
                return "redirect:/egitmen";
            }

            // Dersin eğitmene ait olup olmadığını kontrol et
            String dersKontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            Integer dersCount = jdbcTemplate.queryForObject(dersKontrolSql, Integer.class, dersId, userId);

            if (dersCount == null || dersCount == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse ödev atama yetkiniz yok!");
                return "redirect:/egitmen";
            }

            // Doğrudan SQL sorgusu ile ödevi güncelle
            String updateSql = "UPDATE odev SET ders_id = ?, aciklama = ? WHERE odev_id = ?";
            int updatedRows = jdbcTemplate.update(updateSql, dersId, aciklama, odevId);
            
            if (updatedRows > 0) {
                redirectAttributes.addFlashAttribute("successMessage", "Ödev başarıyla güncellendi!");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Ödev güncellenemedi!");
            }
            
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ödev güncellenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Ödev Silme
    @GetMapping("/egitmen/odev/sil/{odevId}")
    public String odevSil(@PathVariable Integer odevId, HttpSession session, RedirectAttributes redirectAttributes) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için giriş yapmalısınız!");
            return "redirect:/login";
        }

        try {
            // Ödevin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM odev o " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE o.odev_id = ? AND d.user_id = ?";

            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, odevId, userId);

            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu ödevi silme yetkiniz yok!");
                return "redirect:/egitmen";
            }

            // Ödevi sil
            odevRepository.deleteById(odevId);

            redirectAttributes.addFlashAttribute("successMessage", "Ödev başarıyla silindi!");
            return "redirect:/egitmen";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ödev silinirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }

    // Ödev Detay (AJAX için)
    @GetMapping("/egitmen/odev/detay/{odevId}")
    @ResponseBody
    public Map<String, Object> odevDetay(@PathVariable Integer odevId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Direkt olarak ödev bilgilerini getir - rol ve yetki kontrolü yapmadan
            String sql = "SELECT o.odev_id, o.aciklama, d.ders_id, d.ders_adi " +
                    "FROM odev o " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE o.odev_id = ?";

            // Sorguyu çalıştır
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, odevId);

            // Sonuç kontrolü
            if (rows.isEmpty()) {
                response.put("error", "Ödev bulunamadı!");
                return response;
            }

            // Veriyi al
            Map<String, Object> odevData = rows.get(0);

            // Yanıtı hazırla
            response.put("odevId", odevData.get("odev_id"));
            response.put("aciklama", odevData.get("aciklama"));
            response.put("dersId", odevData.get("ders_id"));
            response.put("dersAdi", odevData.get("ders_adi"));
            response.put("success", true);

            return response;
        } catch (Exception e) {
            // Hata durumunda
            response.put("error", "Ödev detayları alınırken bir hata oluştu: " + e.getMessage());
            return response;
        }
    }

    // Ödev Detay Form (Direkt sayfa yönlendirmesi için)
    @GetMapping("/egitmen/odev/detay-form/{odevId}")
    public String odevDetayForm(@PathVariable Integer odevId, HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için giriş yapmalısınız!");
            return "redirect:/login";
        }

        try {
            // Ödev bilgilerini getir
            String sql = "SELECT o.odev_id, o.aciklama, d.ders_id, d.ders_adi " +
                    "FROM odev o " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE o.odev_id = ?";

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, odevId);

            if (rows.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Ödev bulunamadı!");
                return "redirect:/egitmen";
            }

            Map<String, Object> odevData = rows.get(0);

            // Modalı aç
            model.addAttribute("odevDetay", odevData);
            model.addAttribute("showOdevDetayModal", true);

            // Egitmen paneline yönlendir
            return "redirect:/egitmen#odevler";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ödev detayları alınırken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }
    
    // Profil Bilgilerini Güncelleme
    @PostMapping("/egitmen/profil-guncelle")
    public String profilGuncelle(@RequestParam("ad") String ad,
                               @RequestParam("soyad") String soyad,
                               @RequestParam("email") String email,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }
        
        try {
            // Kullanıcı bilgilerini güncelle
            String sql = "UPDATE [user] SET ad = ?, soyad = ?, email = ? WHERE user_id = ?";
            jdbcTemplate.update(sql, ad, soyad, email, userId);
            
            // Session'daki kullanıcı adını güncelle
            session.setAttribute("userName", ad + " " + soyad);
            
            redirectAttributes.addFlashAttribute("successMessage", "Profil bilgileriniz başarıyla güncellendi.");
            return "redirect:/egitmen#profil-panel";
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Profil güncellenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen#profil-panel";
        }
    }
    
    // Şifre Güncelleme
    @PostMapping("/egitmen/sifre-guncelle")
    public String sifreGuncelle(@RequestParam("mevcutSifre") String mevcutSifre,
                              @RequestParam("yeniSifre") String yeniSifre,
                              @RequestParam("yeniSifreTekrar") String yeniSifreTekrar,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }
        
        // Yeni şifrelerin eşleşip eşleşmediğini kontrol et
        if (!yeniSifre.equals(yeniSifreTekrar)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Yeni şifreler eşleşmiyor!");
            return "redirect:/egitmen#profil-panel";
        }
        
        try {
            // Mevcut şifrenin doğru olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM [user] WHERE user_id = ? AND sifre = ?";
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, userId, mevcutSifre);
            
            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Mevcut şifreniz hatalı!");
                return "redirect:/egitmen#profil-panel";
            }
            
            // Şifreyi güncelle
            String sql = "UPDATE [user] SET sifre = ? WHERE user_id = ?";
            jdbcTemplate.update(sql, yeniSifre, userId);
            
            redirectAttributes.addFlashAttribute("successMessage", "Şifreniz başarıyla güncellendi.");
            return "redirect:/egitmen#profil-panel";
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Şifre güncellenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen#profil-panel";
        }
    }

    // Sertifika Görüntüleme
    @GetMapping("/sertifika/goruntule/{sertifikaId}")
    public String sertifikaGoruntule(@PathVariable Integer sertifikaId, Model model, HttpSession session) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            return "redirect:/login";
        }
        
        try {
            // Sertifika bilgilerini getir
            String sql = "SELECT s.sertifika_id, s.verilis_tarihi, " +
                    "u.user_id, u.ad, u.soyad, u.email, " +
                    "d.ders_id, d.ders_adi " +
                    "FROM sertifika s " +
                    "JOIN [user] u ON s.user_id = u.user_id " +
                    "JOIN ders d ON s.ders_id = d.ders_id " +
                    "WHERE s.sertifika_id = ?";
            
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, sertifikaId);
            
            if (rows.isEmpty()) {
                model.addAttribute("error", "Sertifika bulunamadı!");
                return "sertifika_goruntule";
            }
            
            Map<String, Object> sertifikaData = rows.get(0);
            
            // Sertifika bilgilerini model'e ekle
            model.addAttribute("sertifikaId", sertifikaData.get("sertifika_id"));
            model.addAttribute("ogrenciAd", sertifikaData.get("ad"));
            model.addAttribute("ogrenciSoyad", sertifikaData.get("soyad"));
            model.addAttribute("dersAdi", sertifikaData.get("ders_adi"));
            
            // Veriliş tarihini formatlayarak ekle
            if (sertifikaData.get("verilis_tarihi") != null) {
                LocalDateTime verilisTarihi = ((Timestamp) sertifikaData.get("verilis_tarihi")).toLocalDateTime();
                model.addAttribute("verilisTarihi", verilisTarihi.format(DateTimeFormatter.ofPattern("dd MMMM yyyy")));
            } else {
                model.addAttribute("verilisTarihi", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy")));
            }
            
            // Bugünün tarihini ekle
            model.addAttribute("bugunTarih", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy")));
            
            return "sertifika_goruntule";
        } catch (Exception e) {
            model.addAttribute("error", "Sertifika görüntülenirken bir hata oluştu: " + e.getMessage());
            return "sertifika_goruntule";
        }
    }
    
    // Ödev Düzenleme Form (Direkt sayfa yönlendirmesi için)
    @GetMapping("/egitmen/odev/duzenle-form/{odevId}")
    public String odevDuzenleForm(@PathVariable Integer odevId, HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için giriş yapmalısınız!");
            return "redirect:/login";
        }

        try {
            // Ödev bilgilerini getir
            String sql = "SELECT o.odev_id, o.aciklama, d.ders_id, d.ders_adi " +
                    "FROM odev o " +
                    "JOIN ders d ON o.ders_id = d.ders_id " +
                    "WHERE o.odev_id = ?";

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, odevId);

            if (rows.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Ödev bulunamadı!");
                return "redirect:/egitmen";
            }

            Map<String, Object> odevData = rows.get(0);

            // Modalı aç
            model.addAttribute("odevDuzenle", odevData);
            model.addAttribute("showOdevDuzenleModal", true);

            // Egitmen paneline yönlendir
            return "redirect:/egitmen#odevler";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ödev düzenleme formunu açarken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }
    
    // Yorum detayları
    @GetMapping("/egitmen/yorum/detay/{yorumId}")
    @ResponseBody
    public Map<String, Object> yorumDetay(@PathVariable Integer yorumId, HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        System.out.println("yorumDetay metodu çağrıldı, yorumId: " + yorumId);
        
        try {
            // Doğrudan SQL sorgusu ile yorum bilgilerini getir
            String detaySql = "SELECT y.yorum_id, y.yorum_metni, y.tarih, " +
                    "u.user_id, u.ad, u.soyad, u.email, " +
                    "d.ders_id, d.ders_adi " +
                    "FROM yorum y " +
                    "JOIN [user] u ON y.user_id = u.user_id " +
                    "JOIN ders d ON y.ders_id = d.ders_id " +
                    "WHERE y.yorum_id = ?";
            
            try {
                Map<String, Object> detay = jdbcTemplate.queryForMap(detaySql, yorumId);
                
                response.put("success", true);
                response.put("yorumId", detay.get("yorum_id"));
                response.put("yorumMetni", detay.get("yorum_metni"));
                response.put("tarih", detay.get("tarih"));
                response.put("userId", detay.get("user_id"));
                response.put("userAd", detay.get("ad"));
                response.put("userSoyad", detay.get("soyad"));
                response.put("userEmail", detay.get("email"));
                response.put("dersId", detay.get("ders_id"));
                response.put("dersAdi", detay.get("ders_adi"));
                
                System.out.println("Yorum detayları başarıyla getirildi: " + response);
            } catch (EmptyResultDataAccessException e) {
                response.put("success", false);
                response.put("message", "Yorum bulunamadı!");
                System.out.println("Yorum bulunamadı: " + e.getMessage());
                return response;
            }
            
            return response;
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Yorum detayları alınırken bir hata oluştu: " + e.getMessage());
            System.out.println("Hata: " + e.getMessage());
            e.printStackTrace();
            return response;
        }
    }
    
    // Yorum güncelleme
    @PostMapping("/egitmen/yorum/guncelle")
    public String yorumGuncelle(@RequestParam("yorumId") Integer yorumId,
                             @RequestParam("yorumMetni") String yorumMetni,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        
        System.out.println("yorumGuncelle metodu çağrıldı, yorumId: " + yorumId + ", yorumMetni: " + yorumMetni);
        
        // Oturum kontrolü
        User user = (User) session.getAttribute("user");
        if (user == null || !user.getRol().equals("egitmen")) {
            redirectAttributes.addFlashAttribute("error", "Bu işlemi yapmak için yetkiniz yok!");
            return "redirect:/login";
        }
        
        try {
            // Önce yorumun var olup olmadığını ve eğitmenin kendi yorumu olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM yorum y " +
                    "JOIN ders d ON y.ders_id = d.ders_id " +
                    "WHERE y.yorum_id = ? AND d.user_id = ?";
            
            Integer yorumSayisi = jdbcTemplate.queryForObject(kontrolSql, Integer.class, yorumId, user.getUserId());
            
            if (yorumSayisi == null || yorumSayisi == 0) {
                redirectAttributes.addFlashAttribute("error", "Bu yorumu düzenlemek için yetkiniz yok veya yorum bulunamadı!");
                return "redirect:/egitmen";
            }
            
            // Yorumu güncelle
            String updateSql = "UPDATE yorum SET yorum_metni = ? WHERE yorum_id = ?";
            int affectedRows = jdbcTemplate.update(updateSql, yorumMetni, yorumId);
            
            if (affectedRows > 0) {
                redirectAttributes.addFlashAttribute("success", "Yorum başarıyla güncellendi.");
            } else {
                redirectAttributes.addFlashAttribute("error", "Yorum güncellenirken bir hata oluştu!");
            }
            
        } catch (Exception e) {
            System.out.println("Yorum güncelleme hatası: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Yorum güncellenirken bir hata oluştu: " + e.getMessage());
        }
        
        return "redirect:/egitmen";
    }
    
    // Yeni yorum ekleme
    @PostMapping("/egitmen/yorum/ekle")
    public String yorumEkle(@RequestParam("dersId") Integer dersId,
                          @RequestParam("yorumMetni") String yorumMetni,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }
        
        try {
            // Dersin eğitmene ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM ders WHERE ders_id = ? AND user_id = ?";
            
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, dersId, userId);
            
            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu derse yorum ekleme yetkiniz yok!");
                return "redirect:/egitmen";
            }
            
            // Ders ve kullanıcı nesnelerini al
            Ders ders = jdbcTemplate.queryForObject(
                    "SELECT * FROM ders WHERE ders_id = ?",
                    (rs, rowNum) -> {
                        Ders d = new Ders();
                        d.setDersId(rs.getInt("ders_id"));
                        d.setDersAdi(rs.getString("ders_adi"));
                        return d;
                    },
                    dersId
            );
            
            User user = jdbcTemplate.queryForObject(
                    "SELECT * FROM [user] WHERE user_id = ?",
                    (rs, rowNum) -> {
                        User u = new User();
                        u.setUserId(rs.getInt("user_id"));
                        u.setAd(rs.getString("ad"));
                        u.setSoyad(rs.getString("soyad"));
                        u.setEmail(rs.getString("email"));
                        return u;
                    },
                    userId
            );
            
            // Yeni yorum oluştur
            Yorum yorum = new Yorum();
            yorum.setDers(ders);
            yorum.setUser(user);
            yorum.setYorumMetni(yorumMetni);
            yorum.setTarih(LocalDateTime.now());
            
            // Yorumu kaydet
            yorumRepository.save(yorum);
            
            redirectAttributes.addFlashAttribute("successMessage", "Yorum başarıyla eklendi.");
            return "redirect:/egitmen";
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Yorum eklenirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }
    
    // Yorum silme
    @GetMapping("/egitmen/yorum/sil")
    public String yorumSil(@RequestParam("yorumId") Integer yorumId,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        
        // Oturum kontrolü
        Integer userId = (Integer) session.getAttribute("userId");
        Integer rolId = (Integer) session.getAttribute("userRolId");
        
        if (userId == null || rolId == null || rolId != 3) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bu işlem için yetkiniz yok!");
            return "redirect:/egitmen";
        }
        
        try {
            // Yorumun eğitmene ait bir derse ait olup olmadığını kontrol et
            String kontrolSql = "SELECT COUNT(*) FROM yorum y " +
                    "JOIN ders d ON y.ders_id = d.ders_id " +
                    "WHERE y.yorum_id = ? AND d.user_id = ?";
            
            Integer count = jdbcTemplate.queryForObject(kontrolSql, Integer.class, yorumId, userId);
            
            if (count == null || count == 0) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bu yorumu silme yetkiniz yok!");
                return "redirect:/egitmen";
            }
            
            // Repository yerine doğrudan JDBC kullanarak yorumu sil
            String deleteSql = "DELETE FROM yorum WHERE yorum_id = ?";
            int affectedRows = jdbcTemplate.update(deleteSql, yorumId);
            
            if (affectedRows > 0) {
                redirectAttributes.addFlashAttribute("successMessage", "Yorum başarıyla silindi.");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Yorum silinirken bir hata oluştu: Kayıt bulunamadı.");
            }
            
            return "redirect:/egitmen";
            
        } catch (Exception e) {
            System.out.println("Yorum silme hatası: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Yorum silinirken bir hata oluştu: " + e.getMessage());
            return "redirect:/egitmen";
        }
    }
}
