package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "sertifika")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Sertifika {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sertifika_id")
    private Integer sertifikaId;
    
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @ManyToOne
    @JoinColumn(name = "ders_id", nullable = false)
    private Ders ders;
    
    @Column(name = "verilis_tarihi")
    private LocalDateTime verilisTarihi;
    
    @Column(name = "sertifika_url", length = 500)
    private String sertifikaUrl;
}
