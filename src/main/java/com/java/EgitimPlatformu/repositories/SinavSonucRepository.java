package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.SinavSonuc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SinavSonucRepository extends JpaRepository<SinavSonuc, Integer> {
    // Özel sorgular buraya eklenebilir
}
