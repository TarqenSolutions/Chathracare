package com.example.Nurse.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentExistsResponse {
    private boolean exists;
    private Long studentId;
    private String studentName;
    private String currentSchoolName;
    private boolean isPresent;
    private boolean availableForTransfer;
    private boolean collision;
    private String message;
}
