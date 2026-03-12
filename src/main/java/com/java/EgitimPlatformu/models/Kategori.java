package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "kategori")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Kategori {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "kategori_id")
    private Integer kategoriId;
    
    @Column(name = "kategori_adi", nullable = false, unique = true, length = 100)
    private String kategoriAdi;
    
    @Column(name = "aciklama", columnDefinition = "NVARCHAR(MAX)")
    private String aciklama;
    
    @OneToMany(mappedBy = "kategori")
    private List<Ders> dersler;
}
