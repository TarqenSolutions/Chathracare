package com.example.Nurse.service;

import com.example.Nurse.entity.School;
import com.example.Nurse.entity.ScreeningSession;
import com.example.Nurse.exception.ResourceNotFoundException;
import com.example.Nurse.repository.SchoolRepository;
import com.example.Nurse.repository.ScreeningSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ScreeningSessionService {

    private final ScreeningSessionRepository sessionRepository;
    private final SchoolRepository schoolRepository;

    @Transactional
    public ScreeningSession createSession(Long schoolId, String classFilter, String sectionFilter, Long nurseId) {
        // Deactivate any existing active session for this school
        sessionRepository.findActiveSessionBySchool(schoolId).ifPresent(s -> {
            s.setIsActive(false);
            sessionRepository.save(s);
        });

        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School not found with id: " + schoolId));

        String token = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        ScreeningSession session = ScreeningSession.builder()
                .sessionToken(token)
                .sessionCode("SCR-" + token)
                .school(school)
                .classFilter(classFilter)
                .sectionFilter(sectionFilter)
                .nurseId(nurseId)
                .isActive(true)
                .build();

        return sessionRepository.save(session);
    }

    public List<ScreeningSession> getActiveSessions() {
        return sessionRepository.findByIsActiveTrue();
    }

    public List<ScreeningSession> getNurseActiveSessions(Long nurseId) {
        return sessionRepository.findByNurseIdAndIsActiveTrue(nurseId);
    }

    @Transactional
    public void endSession(Long sessionId) {
        ScreeningSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found with id: " + sessionId));
        session.setIsActive(false);
        sessionRepository.save(session);
    }

    public ScreeningSession getSessionByToken(String token) {
        return sessionRepository.findBySessionToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid session token: " + token));
    }
}
