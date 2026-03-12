package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Sertifika;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SertifikaRepository extends JpaRepository<Sertifika, Integer> {
    // Özel sorgular buraya eklenebilir
}
