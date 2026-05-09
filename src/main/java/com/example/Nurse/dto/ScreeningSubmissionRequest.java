package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScreeningSubmissionRequest {
    private Long studentId;
    private Long nurseId;

    // Physical measurements
    private Double height;
    private Double weight;
    private String bloodPressure;
    private Integer heartRate;
    private Double temperature;
    private String bloodGroup;

    // Dynamic answers: question_id → answer
    // Example: { "1": "Peanuts", "2": "None", "4": "yes" }
    private Map<String, String> answers;
}