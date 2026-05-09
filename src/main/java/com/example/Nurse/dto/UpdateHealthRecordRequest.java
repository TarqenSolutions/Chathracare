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
public class UpdateHealthRecordRequest {
    private Double height;
    private Double weight;
    private String bloodPressure;
    private Integer heartRate;
    private Double temperature;
    private String bloodGroup;
    private Map<String, String> answers;
    private String sessionToken;
    private Long updatedByNurseId;
    private String healthStatus;
}
