package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "odev")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Odev {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "odev_id")
    private Integer odevId;
    
    @ManyToOne
    @JoinColumn(name = "ders_id", nullable = false)
    private Ders ders;
    
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @Column(name = "aciklama", length = 1000)
    private String aciklama;
}
