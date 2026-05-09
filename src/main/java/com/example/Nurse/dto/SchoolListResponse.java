package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchoolListResponse {
    private Long schoolId;
    private String schoolName;
    private String address;
    private String principalName;
    private String phoneNumber;
    private String govtRegId;
    private Integer nurseCount;
    private Integer studentCount;
    private boolean isScreeningUnlocked;
}