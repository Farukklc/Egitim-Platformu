package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "yorum")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Yorum {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "yorum_id")
    private Integer yorumId;
    
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @ManyToOne
    @JoinColumn(name = "ders_id", nullable = false)
    private Ders ders;
    
    @Column(name = "yorum_metni", columnDefinition = "NVARCHAR(MAX)")
    private String yorumMetni;
    
    @Column(name = "tarih")
    private LocalDateTime tarih;
}
