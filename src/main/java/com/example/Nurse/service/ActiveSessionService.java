package com.example.Nurse.service;

import com.example.Nurse.entity.ActiveSession;
import com.example.Nurse.repository.ActiveSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ActiveSessionService {

    private final ActiveSessionRepository activeSessionRepository;

    /**
     * Record a new login session for staff (ADMIN / NURSE)
     */
    @Transactional
    public ActiveSession recordStaffLogin(String email, String name, String role, Long nurseId, String ipAddress, String deviceDetails, String sessionToken) {
        // Deactivate any existing sessions for this user
        activeSessionRepository.deactivateAllSessionsForUser(email);

        ActiveSession session = ActiveSession.builder()
                .sessionToken(sessionToken)
                .userName(name)
                .userEmail(email)
                .role(ActiveSession.SessionRole.valueOf(role))
                .nurseId(nurseId)
                .ipAddress(ipAddress)
                .deviceDetails(deviceDetails)
                .loginTime(LocalDateTime.now())
                .lastActivityTime(LocalDateTime.now())
                .isActive(true)
                .build();

        return activeSessionRepository.save(session);
    }

    /**
     * Record a new login session for a student
     */
    @Transactional
    public ActiveSession recordStudentLogin(String studentSchoolId, String name, Long studentId, String ipAddress, String deviceDetails, String sessionToken) {
        // Deactivate any existing sessions for this student
        activeSessionRepository.deactivateAllSessionsForStudent(studentSchoolId);

        ActiveSession session = ActiveSession.builder()
                .sessionToken(sessionToken)
                .userName(name)
                .userEmail(studentSchoolId) // Use studentSchoolId as identifier
                .role(ActiveSession.SessionRole.STUDENT)
                .studentId(studentId)
                .studentSchoolId(studentSchoolId)
                .ipAddress(ipAddress)
                .deviceDetails(deviceDetails)
                .loginTime(LocalDateTime.now())
                .lastActivityTime(LocalDateTime.now())
                .isActive(true)
                .build();

        return activeSessionRepository.save(session);
    }

    /**
     * End a session on logout
     */
    @Transactional
    public void recordLogout(String token) {
        activeSessionRepository.findBySessionToken(token)
                .ifPresent(session -> {
                    session.setIsActive(false);
                    activeSessionRepository.save(session);
                });
    }

    /**
     * End all sessions for a user (by email)
     */
    @Transactional
    public void endAllSessionsForUser(String email) {
        activeSessionRepository.deactivateAllSessionsForUser(email);
    }

    /**
     * Update activity timestamp (heartbeat)
     */
    @Transactional
    public void updateActivity(String token) {
        activeSessionRepository.findBySessionToken(token)
                .ifPresent(session -> {
                    session.setLastActivityTime(LocalDateTime.now());
                    activeSessionRepository.save(session);
                });
    }

    /**
     * Get all currently active sessions
     */
    @Transactional(readOnly = true)
    public List<ActiveSession> getActiveSessions() {
        return activeSessionRepository.findByIsActiveTrueOrderByLoginTimeDesc();
    }

    /**
     * Get active sessions by role
     */
    @Transactional(readOnly = true)
    public List<ActiveSession> getActiveSessionsByRole(ActiveSession.SessionRole role) {
        return activeSessionRepository.findByIsActiveTrueAndRoleOrderByLoginTimeDesc(role);
    }

    /**
     * Get counts summary
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getActiveSessionsSummary() {
        Map<String, Object> summary = new HashMap<>();

        long totalActive = activeSessionRepository.countByIsActiveTrue();
        long activeNurses = activeSessionRepository.countByIsActiveTrueAndRole(ActiveSession.SessionRole.NURSE);
        long activeStudents = activeSessionRepository.countByIsActiveTrueAndRole(ActiveSession.SessionRole.STUDENT);
        long activeAdmins = activeSessionRepository.countByIsActiveTrueAndRole(ActiveSession.SessionRole.ADMIN);

        List<ActiveSession> nurseSessions = activeSessionRepository
                .findByIsActiveTrueAndRoleOrderByLoginTimeDesc(ActiveSession.SessionRole.NURSE);
        List<Map<String, Object>> nurseDetails = nurseSessions.stream()
                .map(s -> {
                    Map<String, Object> detail = new HashMap<>();
                    detail.put("id", s.getId());
                    detail.put("name", s.getUserName());
                    detail.put("email", s.getUserEmail());
                    detail.put("nurseId", s.getNurseId());
                    detail.put("loginTime", s.getLoginTime().toString());
                    detail.put("lastActivity", s.getLastActivityTime().toString());
                    detail.put("ipAddress", s.getIpAddress());
                    detail.put("deviceDetails", s.getDeviceDetails());
                    return detail;
                })
                .collect(Collectors.toList());

        List<ActiveSession> studentSessions = activeSessionRepository
                .findByIsActiveTrueAndRoleOrderByLoginTimeDesc(ActiveSession.SessionRole.STUDENT);
        List<Map<String, Object>> studentDetails = studentSessions.stream()
                .map(s -> {
                    Map<String, Object> detail = new HashMap<>();
                    detail.put("id", s.getId());
                    detail.put("name", s.getUserName());
                    detail.put("studentSchoolId", s.getStudentSchoolId());
                    detail.put("loginTime", s.getLoginTime().toString());
                    detail.put("lastActivity", s.getLastActivityTime().toString());
                    detail.put("ipAddress", s.getIpAddress());
                    detail.put("deviceDetails", s.getDeviceDetails());
                    return detail;
                })
                .collect(Collectors.toList());

        List<ActiveSession> adminSessions = activeSessionRepository
                .findByIsActiveTrueAndRoleOrderByLoginTimeDesc(ActiveSession.SessionRole.ADMIN);
        List<Map<String, Object>> adminDetails = adminSessions.stream()
                .map(s -> {
                    Map<String, Object> detail = new HashMap<>();
                    detail.put("id", s.getId());
                    detail.put("name", s.getUserName());
                    detail.put("email", s.getUserEmail());
                    detail.put("loginTime", s.getLoginTime().toString());
                    detail.put("lastActivity", s.getLastActivityTime().toString());
                    detail.put("ipAddress", s.getIpAddress());
                    detail.put("deviceDetails", s.getDeviceDetails());
                    return detail;
                })
                .collect(Collectors.toList());

        summary.put("totalActive", totalActive);
        summary.put("activeNurses", activeNurses);
        summary.put("activeStudents", activeStudents);
        summary.put("activeAdmins", activeAdmins);
        summary.put("nurseDetails", nurseDetails);
        summary.put("studentDetails", studentDetails);
        summary.put("adminDetails", adminDetails);

        return summary;
    }

    /**
     * Cleanup stale sessions - runs every 5 minutes.
     * Sessions with no activity for 25 hours (JWT expiry is 24h) are auto-deactivated.
     */
    @Scheduled(fixedRate = 300000) // Every 5 minutes
    @Transactional
    public void cleanupStaleSessions() {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(25);
        int cleaned = activeSessionRepository.deactivateStaleSessionsBefore(cutoff);
        if (cleaned > 0) {
            System.out.println("Cleaned up " + cleaned + " stale sessions");
        }
    }
}
