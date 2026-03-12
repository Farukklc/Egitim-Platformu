package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Modul;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ModulRepository extends JpaRepository<Modul, Integer> {
    // Özel sorgular buraya eklenebilir
}
