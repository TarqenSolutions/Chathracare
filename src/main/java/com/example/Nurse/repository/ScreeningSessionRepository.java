package com.example.Nurse.repository;

import com.example.Nurse.entity.ScreeningSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ScreeningSessionRepository extends JpaRepository<ScreeningSession, Long> {
    
    @Query("SELECT s FROM ScreeningSession s WHERE s.school.id = :schoolId AND s.isActive = true")
    Optional<ScreeningSession> findActiveSessionBySchool(Long schoolId);
    
    List<ScreeningSession> findByIsActiveTrue();
    
    Optional<ScreeningSession> findBySessionToken(String sessionToken);
    
    List<ScreeningSession> findByNurseIdAndIsActiveTrue(Long nurseId);
}
