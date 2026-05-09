package com.example.Nurse.controller;

import com.example.Nurse.dto.*;
import com.example.Nurse.service.HealthCardService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/health-card")
@RequiredArgsConstructor
public class HealthCardController {

    private final HealthCardService healthCardService;

    /**
     * Generate health card with QR code for student
     * Nurse/Admin only
     *
     * POST /api/health-card/generate
     */
    @PostMapping("/generate")
    public ResponseEntity<HealthCardResponse> generateHealthCard(
            @RequestBody GenerateHealthCardRequest request,
            HttpServletRequest httpRequest) {

        HealthCardResponse response = healthCardService.generateHealthCard(request, httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get health card for student
     * Student can get own card, Nurse/Admin can get any
     *
     * GET /api/health-card/student/{studentId}
     */
    @GetMapping("/student/{studentId}")
    public ResponseEntity<HealthCardResponse> getHealthCard(
            @PathVariable Long studentId,
            HttpServletRequest httpRequest) {

        HealthCardResponse response = healthCardService.getHealthCard(studentId, httpRequest);
        if (response == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(response);
    }

    /**
     * Scan QR code and get medical history
     * PUBLIC endpoint - no authentication needed (for emergency use)
     *
     * POST /api/health-card/scan
     */
    @PostMapping("/scan")
    public ResponseEntity<MedicalHistoryResponse> scanQRCode(@RequestBody QRCodeScanRequest request) {
        MedicalHistoryResponse response = healthCardService.scanQRCode(request);
        return ResponseEntity.ok(response);
    }
}