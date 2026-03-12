package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "sinav_sonuc")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinavSonuc {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sinav_sonuc_id")
    private Integer sinavSonucId;
    
    @ManyToOne
    @JoinColumn(name = "sinav_id", nullable = false)
    private Sinav sinav;
    
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @Column(name = "puan", nullable = false, precision = 5, scale = 2)
    private BigDecimal puan;
}
