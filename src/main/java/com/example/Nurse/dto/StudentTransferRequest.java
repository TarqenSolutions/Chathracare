package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StudentTransferRequest {
    private String phone;
    private Long newSchoolId;
}
