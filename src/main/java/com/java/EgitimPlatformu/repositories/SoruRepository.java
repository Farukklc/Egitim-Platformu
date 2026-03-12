package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Soru;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SoruRepository extends JpaRepository<Soru, Integer> {
    // Özel sorgular buraya eklenebilir
}
