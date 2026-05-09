package com.example.Nurse.repository;

import com.example.Nurse.entity.ActiveSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ActiveSessionRepository extends JpaRepository<ActiveSession, Long> {

    List<ActiveSession> findByIsActiveTrueOrderByLoginTimeDesc();

    List<ActiveSession> findByIsActiveTrueAndRoleOrderByLoginTimeDesc(ActiveSession.SessionRole role);

    long countByIsActiveTrueAndRole(ActiveSession.SessionRole role);

    long countByIsActiveTrue();

    Optional<ActiveSession> findBySessionToken(String sessionToken);

    Optional<ActiveSession> findByUserEmailAndIsActiveTrue(String userEmail);

    Optional<ActiveSession> findByStudentSchoolIdAndIsActiveTrue(String studentSchoolId);

    @Modifying
    @Query("UPDATE ActiveSession a SET a.isActive = false WHERE a.lastActivityTime < :cutoff AND a.isActive = true")
    int deactivateStaleSessionsBefore(@Param("cutoff") LocalDateTime cutoff);

    @Modifying
    @Query("UPDATE ActiveSession a SET a.isActive = false WHERE a.userEmail = :email AND a.isActive = true")
    int deactivateAllSessionsForUser(@Param("email") String email);

    @Modifying
    @Query("UPDATE ActiveSession a SET a.isActive = false WHERE a.studentSchoolId = :studentSchoolId AND a.isActive = true")
    int deactivateAllSessionsForStudent(@Param("studentSchoolId") String studentSchoolId);
}
