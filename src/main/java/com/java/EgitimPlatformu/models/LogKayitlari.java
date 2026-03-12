package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "log_kayitlari")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LogKayitlari {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Integer logId;
    
    @Column(name = "tablo_adi", length = 100)
    private String tabloAdi;
    
    @Column(name = "islem_turu", length = 20)
    private String islemTuru;
    
    @Column(name = "aciklama", length = 1000)
    private String aciklama;
    
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
    
    @Column(name = "tarih")
    private LocalDateTime tarih;
}
