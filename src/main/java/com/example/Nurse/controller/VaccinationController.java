package com.example.Nurse.controller;

import com.example.Nurse.entity.VaccinationRecord;
import com.example.Nurse.service.VaccinationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vaccinations")
@RequiredArgsConstructor
public class VaccinationController {
    private final VaccinationService vaccinationService;

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<VaccinationRecord>> getStudentVaccinations(@PathVariable Long studentId) {
        return ResponseEntity.ok(vaccinationService.getRecordsByStudent(studentId));
    }

    @PostMapping("/student/{studentId}")
    public ResponseEntity<VaccinationRecord> updateVaccination(
            @PathVariable Long studentId,
            @RequestBody VaccinationRecord record) {
        return ResponseEntity.ok(vaccinationService.saveOrUpdateRecord(studentId, record));
    }
}
