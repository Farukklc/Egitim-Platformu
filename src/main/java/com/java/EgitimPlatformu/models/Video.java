package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "video")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Video {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "video_id")
    private Integer videoId;
    
    @Column(name = "video_adi", nullable = false, length = 150)
    private String videoAdi;
    
    @Column(name = "video_url", nullable = false, length = 500)
    private String videoUrl;
    
    @ManyToOne
    @JoinColumn(name = "modul_id", nullable = false)
    private Modul modul;
    
    @ManyToOne
    @JoinColumn(name = "ders_id", nullable = false)
    private Ders ders;
}
