package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.OdevTeslim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OdevTeslimRepository extends JpaRepository<OdevTeslim, Integer> {
    // Özel sorgular buraya eklenebilir
}
