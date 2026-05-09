package com.example.Nurse.controller;

import com.example.Nurse.service.ActiveSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/active-sessions")
@RequiredArgsConstructor
public class ActiveSessionController {

    private final ActiveSessionService activeSessionService;

    /**
     * GET /api/admin/active-sessions
     * Returns a full summary of all active sessions:
     *  - counts for admin, nurse, student
     *  - detailed lists with names, IPs, login time
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getActiveSessions() {
        return ResponseEntity.ok(activeSessionService.getActiveSessionsSummary());
    }
}
