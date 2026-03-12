package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "odeme")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Odeme {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "odeme_id")
    private Integer odemeId;
    
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @ManyToOne
    @JoinColumn(name = "ders_id", nullable = false)
    private Ders ders;
    
    @Column(name = "tutar", nullable = false, precision = 10, scale = 2)
    private BigDecimal tutar;
    
    @Column(name = "odeme_tarihi")
    private LocalDateTime odemeTarihi;
}
