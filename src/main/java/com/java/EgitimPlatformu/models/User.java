package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "[user]") // SQL Server'da ayrılmış kelimeler için köşeli parantez kullanılır
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "user_id")
    private Integer userId;
    
    @Column(name = "ad", nullable = false, length = 50)
    private String ad;
    
    @Column(name = "soyad", nullable = false, length = 50)
    private String soyad;
    
    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;
    
    @Column(name = "sifre", nullable = false, length = 255)
    private String sifre;
    
    @Column(name = "kayit_tarihi")
    private LocalDateTime kayitTarihi;
    
    @ManyToOne
    @JoinColumn(name = "rol_id")
    private Rol rol;
    
    @Column(name = "EncryptedTCNo")
    private byte[] encryptedTCNo;
    
    // Form işlemleri için kullanılan geçici alan (veritabanında saklanmaz)
    @Transient
    private String tcNo;
    
    // İlişkiler
    @OneToMany(mappedBy = "user")
    private List<Ders> dersler;
}
