package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class StudentLoginResponseDTO {
    private String token;
    private Long studentId;
    private String studentSchoolId;
    private String name;
    private String role;
    private Long currentSchoolId;
    private boolean mfaRequired;
    private String mfaToken;
}
