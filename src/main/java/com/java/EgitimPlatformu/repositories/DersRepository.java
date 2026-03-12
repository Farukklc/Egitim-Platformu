package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Ders;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DersRepository extends JpaRepository<Ders, Integer> {
    // Özel sorgular buraya eklenebilir
}
