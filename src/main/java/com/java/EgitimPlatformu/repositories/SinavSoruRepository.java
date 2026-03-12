package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.SinavSoru;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SinavSoruRepository extends JpaRepository<SinavSoru, Integer> {
    // Özel sorgular buraya eklenebilir
}
