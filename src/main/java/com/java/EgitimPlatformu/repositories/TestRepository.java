package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Test;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TestRepository extends JpaRepository<Test, Integer> {
    // Özel sorgular buraya eklenebilir
}
