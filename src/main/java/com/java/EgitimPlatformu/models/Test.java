package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "test")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Test {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "test_id")
    private Integer testId;
    
    @ManyToOne
    @JoinColumn(name = "ders_id", nullable = false)
    private Ders ders;
    
    @ManyToOne
    @JoinColumn(name = "modul_id", nullable = false)
    private Modul modul;
    
    @Column(name = "test_adi", nullable = false, length = 100)
    private String testAdi;
}
