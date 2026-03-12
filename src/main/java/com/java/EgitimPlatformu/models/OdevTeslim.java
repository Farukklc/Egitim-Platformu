package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "odev_teslim")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OdevTeslim {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "teslim_id")
    private Integer teslimId;
    
    @ManyToOne
    @JoinColumn(name = "odev_id", nullable = false)
    private Odev odev;
    
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @Column(name = "dosya_url", length = 500)
    private String dosyaUrl;
    
    @Column(name = "teslim_tarihi")
    private LocalDateTime teslimTarihi;
}
