package com.example.Nurse.controller;

import com.example.Nurse.dto.*;
import com.example.Nurse.service.SchoolManagementService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/schools")
@RequiredArgsConstructor
public class SchoolManagementController {

    private final SchoolManagementService schoolManagementService;

    @GetMapping
    public ResponseEntity<List<SchoolListResponse>> getAllSchools() {
        return ResponseEntity.ok(schoolManagementService.getAllSchools());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SchoolDetailResponse> getSchoolById(@PathVariable Long id) {
        return ResponseEntity.ok(schoolManagementService.getSchoolById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SchoolDetailResponse> updateSchool(
            @PathVariable Long id,
            @RequestBody UpdateSchoolRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(schoolManagementService.updateSchoolDetails(id, request, httpRequest));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteSchool(@PathVariable Long id, HttpServletRequest httpRequest) {
        schoolManagementService.deleteSchool(id, httpRequest);
        return ResponseEntity.ok(Map.of("message", "School deleted successfully"));
    }

    @GetMapping("/{id}/nurses")
    public ResponseEntity<List<SchoolDetailResponse.AssignedNurse>> getSchoolNurses(@PathVariable Long id) {
        return ResponseEntity.ok(schoolManagementService.getAssignedNurses(id));
    }

    @GetMapping("/statistics")
    public ResponseEntity<SchoolStatisticsResponse> getStatistics() {
        return ResponseEntity.ok(schoolManagementService.getSchoolStatistics());
    }
}