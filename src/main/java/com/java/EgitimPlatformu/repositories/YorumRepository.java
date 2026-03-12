package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Yorum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface YorumRepository extends JpaRepository<Yorum, Integer> {
    // Özel sorgular buraya eklenebilir
}
