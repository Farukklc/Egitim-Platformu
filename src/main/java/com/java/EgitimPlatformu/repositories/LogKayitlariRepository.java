package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.LogKayitlari;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LogKayitlariRepository extends JpaRepository<LogKayitlari, Integer> {
    // Özel sorgular buraya eklenebilir
}
