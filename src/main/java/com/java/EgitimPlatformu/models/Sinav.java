package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "sinav")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Sinav {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sinav_id")
    private Integer sinavId;
    
    @ManyToOne
    @JoinColumn(name = "ders_id", nullable = false)
    private Ders ders;
    
    @Column(name = "aciklama", length = 1000)
    private String aciklama;
    
    @OneToMany(mappedBy = "sinav")
    private List<SinavSonuc> sinavSonuclari;
}
