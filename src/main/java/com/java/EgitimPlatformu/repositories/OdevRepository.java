package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Odev;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OdevRepository extends JpaRepository<Odev, Integer> {
    // Özel sorgular buraya eklenebilir
}
