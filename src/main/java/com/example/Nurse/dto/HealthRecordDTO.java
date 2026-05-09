package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthRecordDTO {
    private Long studentId;
    private Long nurseId;
    private Double height;
    private Double weight;
    private String bloodPressure;
    private Integer heartRate;
    private Double temperature;
    private String bloodGroup;
    private String allergies;
    private String chronicConditions;
    private String currentMedications;
    private String visionStatus;
    private String hearingStatus;
    private String vaccinationStatus;
    private String notes;
}
