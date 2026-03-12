package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "sinav_soru")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinavSoru {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sinav_soru_id")
    private Integer sinavSoruId;
    
    @ManyToOne
    @JoinColumn(name = "sinav_id", nullable = false)
    private Sinav sinav;
    
    @Column(name = "icerik", nullable = false, columnDefinition = "NVARCHAR(MAX)")
    private String icerik;
    
    @Column(name = "secenek_a", length = 255)
    private String secenekA;
    
    @Column(name = "secenek_b", length = 255)
    private String secenekB;
    
    @Column(name = "secenek_c", length = 255)
    private String secenekC;
    
    @Column(name = "secenek_d", length = 255)
    private String secenekD;
    
    @Column(name = "dogru_cevap", nullable = false, length = 255)
    private String dogruCevap;
}
