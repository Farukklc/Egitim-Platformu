package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    // Özel sorgular buraya eklenebilir
}
