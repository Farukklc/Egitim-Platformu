package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Sinav;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SinavRepository extends JpaRepository<Sinav, Integer> {
    // Özel sorgular buraya eklenebilir
}
