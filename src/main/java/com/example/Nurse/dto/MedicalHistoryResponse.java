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
public class MedicalHistoryResponse {
    private Long studentId;
    private String studentName;
    private String studentSchoolId;
    private String dateOfBirth;
    private String bloodGroup;
    private String currentSchool;

    // Latest screening
    private LatestScreening latestScreening;

    // Complete history
    private List<HistoryRecord> medicalHistory;

    // Emergency info
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String parentName;
    private String parentPhone;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LatestScreening {
        private String date;
        private Double height;
        private Double weight;
        private String bloodPressure;
        private Integer heartRate;
        private Double temperature;
        private List<ResponseItem> responses;

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @Builder
        public static class ResponseItem {
            private String questionText;
            private String answer;
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HistoryRecord {
        private String date;
        private Double height;
        private Double weight;
        private String bloodPressure;
        private String notes;
        private List<ResponseItem> responses;

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @Builder
        public static class ResponseItem {
            private String questionText;
            private String answer;
        }
    }
}