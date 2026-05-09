package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SchoolRegistrationResponseDTO {
        private Long schoolId;
        private String schoolName;
        private String govtRegId;
        private String message;

}
