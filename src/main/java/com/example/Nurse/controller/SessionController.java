package com.example.Nurse.controller;

import com.example.Nurse.entity.ScreeningSession;
import com.example.Nurse.service.ScreeningSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final ScreeningSessionService sessionService;

    @PostMapping("/create")
    public ResponseEntity<ScreeningSession> createSession(@RequestBody Map<String, Object> request) {
        Long schoolId = Long.valueOf(request.get("schoolId").toString());
        String classFilter = (String) request.get("classFilter");
        String sectionFilter = (String) request.get("sectionFilter");
        Long nurseId = Long.valueOf(request.get("nurseId").toString());

        return ResponseEntity.ok(sessionService.createSession(schoolId, classFilter, sectionFilter, nurseId));
    }

    @GetMapping("/active")
    public ResponseEntity<List<ScreeningSession>> getActiveSessions() {
        return ResponseEntity.ok(sessionService.getActiveSessions());
    }

    @GetMapping("/nurse/{nurseId}/active")
    public ResponseEntity<List<ScreeningSession>> getNurseActiveSessions(@PathVariable Long nurseId) {
        return ResponseEntity.ok(sessionService.getNurseActiveSessions(nurseId));
    }

    @PostMapping("/{sessionId}/end")
    public ResponseEntity<Void> endSession(@PathVariable Long sessionId) {
        sessionService.endSession(sessionId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/token/{token}")
    public ResponseEntity<ScreeningSession> getSessionByToken(@PathVariable String token) {
        return ResponseEntity.ok(sessionService.getSessionByToken(token));
    }
}
