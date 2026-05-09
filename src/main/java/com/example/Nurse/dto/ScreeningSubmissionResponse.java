package com.example.Nurse.dto;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScreeningSubmissionResponse {
    private Long recordId;
    private Long studentId;
    private String message;
    private LocalDate screeningDate;
    private Boolean success;
}
