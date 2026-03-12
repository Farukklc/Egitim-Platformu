package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "ders")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Ders {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ders_id")
    private Integer dersId;
    
    @Column(name = "ders_adi", nullable = false, length = 150)
    private String dersAdi;
    
    @ManyToOne
    @JoinColumn(name = "kategori_id", nullable = false)
    private Kategori kategori;
    
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @OneToMany(mappedBy = "ders")
    private List<Modul> moduller;
}
