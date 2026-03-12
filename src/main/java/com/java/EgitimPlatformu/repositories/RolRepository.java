package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.Rol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RolRepository extends JpaRepository<Rol, Integer> {
    // Özel sorgular buraya eklenebilir
}
