package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "soru")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Soru {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "soru_id")
    private Integer soruId;
    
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
    
    @ManyToOne
    @JoinColumn(name = "video_id", nullable = false)
    private Video video;
    
    @ManyToOne
    @JoinColumn(name = "modul_id", nullable = false)
    private Modul modul;
}
