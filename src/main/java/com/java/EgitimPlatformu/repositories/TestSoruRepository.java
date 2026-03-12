package com.java.EgitimPlatformu.repositories;

import com.java.EgitimPlatformu.models.TestSoru;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestSoruRepository extends JpaRepository<TestSoru, Integer> {
    // Test ID'sine göre test sorularını getir
    @Query("SELECT ts FROM TestSoru ts WHERE ts.test.testId = :testId")
    List<TestSoru> findByTestId(@Param("testId") Integer testId);
}
