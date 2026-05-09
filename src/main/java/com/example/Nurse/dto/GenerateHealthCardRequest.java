package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GenerateHealthCardRequest {
    private Long studentId;
    private Long nurseId;
    private Integer validityYears;  // How many years card is valid (default 1)
}