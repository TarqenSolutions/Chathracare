package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScreeningDataResponse {
    private Long id;
    private Long studentId;
    private String studentName;
    private String studentSchoolId;

    // Physical measurements
    private Double height;
    private Double weight;
    private String bloodPressure;
    private Integer heartRate;
    private Double temperature;
    private String bloodGroup;

    // Structured responses
    private List<ResponseItem> responses;

    private String lastScreeningDate;
    private String archivedAt;
    private Long recordedByNurseId;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ResponseItem {
        private Long questionId;
        private String questionText;
        private String questionCode;
        private String answer;
        private String answeredAt;
    }
}