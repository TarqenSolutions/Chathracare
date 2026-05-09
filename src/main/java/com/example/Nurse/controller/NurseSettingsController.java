package com.example.Nurse.controller;

import com.example.Nurse.dto.MfaVerificationRequestDTO;
import com.example.Nurse.dto.PasswordChangeRequestDTO;
import com.example.Nurse.dto.SettingsDTO;
import com.example.Nurse.service.SettingsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class NurseSettingsController {

    private final SettingsService settingsService;

    @GetMapping
    public ResponseEntity<SettingsDTO> getSettings(HttpServletRequest request) {
        return ResponseEntity.ok(settingsService.getSettings(request));
    }

    @PutMapping
    public ResponseEntity<SettingsDTO> updateSettings(@RequestBody SettingsDTO settingsDTO, HttpServletRequest request) {
        return ResponseEntity.ok(settingsService.updateSettings(settingsDTO, request));
    }

    @PostMapping("/change-password/request")
    public ResponseEntity<Map<String, String>> requestPasswordChange(HttpServletRequest request) {
        String mfaToken = settingsService.requestPasswordChange(request);
        return ResponseEntity.ok(Map.of("mfaToken", mfaToken, "message", "MFA code sent to your registered phone"));
    }

    @PostMapping("/change-password/verify")
    public ResponseEntity<Map<String, String>> verifyAndChangePassword(@RequestBody PasswordChangeRequestDTO request, HttpServletRequest httpRequest) {
        settingsService.verifyAndChangePassword(request, httpRequest);
        return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
    }
}
