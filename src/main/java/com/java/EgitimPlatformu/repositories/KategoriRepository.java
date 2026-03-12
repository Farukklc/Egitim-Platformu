package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Kategori;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface KategoriRepository extends JpaRepository<Kategori, Integer> {
    // Özel sorgular buraya eklenebilir
}
