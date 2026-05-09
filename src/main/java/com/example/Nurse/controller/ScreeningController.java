package com.example.Nurse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

import com.example.Nurse.dto.QuestionResponse;
import com.example.Nurse.dto.ScreeningDataResponse;
import com.example.Nurse.dto.ScreeningSubmissionRequest;
import com.example.Nurse.dto.ScreeningSubmissionResponse;
import com.example.Nurse.entity.HealthRecords;
import com.example.Nurse.service.ScreeningService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/screening")
@RequiredArgsConstructor
public class ScreeningController {

    private final ScreeningService screeningService;

    /**
     * GET /api/screening/questions
     */
    @GetMapping("/questions")
    public ResponseEntity<List<QuestionResponse>> getQuestions() {
        return ResponseEntity.ok(screeningService.getActiveQuestions());
    }

    /**
     * POST /api/screening/submit
     */
    @PostMapping("/submit")
    public ResponseEntity<ScreeningSubmissionResponse> submitScreening(
            @RequestBody ScreeningSubmissionRequest request,
            HttpServletRequest httpRequest) {

        HealthRecords record = screeningService.submitScreening(request, httpRequest);

        ScreeningSubmissionResponse response = ScreeningSubmissionResponse.builder()
                .recordId(record.getId())
                .studentId(record.getStudent().getId())
                .screeningDate(record.getLastScreeningDate())
                .message("Screening submitted successfully")
                .success(true)
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/screening/student/{studentId}
     */
    @GetMapping("/student/{studentId}")
    public ResponseEntity<ScreeningDataResponse> getScreeningData(
            @PathVariable Long studentId,
            @RequestParam(required = false) String token) {

        return ResponseEntity.ok(screeningService.getScreeningData(studentId, token));
    }

    /**
     * GET /api/screening/student/{studentId}/history
     */
    @GetMapping("/student/{studentId}/history")
    public ResponseEntity<List<ScreeningDataResponse>> getScreeningHistory(
            @PathVariable Long studentId) {

        return ResponseEntity.ok(screeningService.getScreeningHistory(studentId));
    }

    /**
     * GET /api/screening/school/{schoolId}
     */
    @GetMapping("/school/{schoolId}")
    public ResponseEntity<List<ScreeningDataResponse>> getLatestScreeningsBySchool(
            @PathVariable Long schoolId) {

        return ResponseEntity.ok(screeningService.getLatestScreeningsBySchool(schoolId));
    }

    /**
     * PUT /api/screening/student/{studentId}/update-current
     */
    @PutMapping("/student/{studentId}/update-current")
    public ResponseEntity<HealthRecords> updateCurrentHealthRecord(
            @PathVariable Long studentId,
            @RequestBody com.example.Nurse.dto.UpdateHealthRecordRequest request) {

        return ResponseEntity.ok(screeningService.updateCurrentHealthRecord(studentId, request));
    }

    /**
     * POST /api/screening/student/{studentId}/verify
     */
    @PostMapping("/student/{studentId}/verify")
    public ResponseEntity<Void> verifyScreening(@PathVariable Long studentId) {
        screeningService.verifyScreening(studentId);
        return ResponseEntity.ok().build();
    }
}
