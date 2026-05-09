package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateSchoolRequest {
    private String schoolName;
    private String address;
    private String principalName;
    private String phoneNumber;
    private String govtRegId;
    private Boolean isScreeningUnlocked;
}