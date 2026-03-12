package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.BitmisDersler;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BitmisDerslerRepository extends JpaRepository<BitmisDersler, Integer> {
    // Özel sorgular buraya eklenebilir
}
