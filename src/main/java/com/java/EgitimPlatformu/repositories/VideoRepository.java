package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Video;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VideoRepository extends JpaRepository<Video, Integer> {
    // Özel sorgular buraya eklenebilir
}
