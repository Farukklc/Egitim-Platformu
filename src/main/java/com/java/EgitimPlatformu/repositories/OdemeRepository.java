package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Odeme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OdemeRepository extends JpaRepository<Odeme, Integer> {
    // Özel sorgular buraya eklenebilir
}
