package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NurseDTO {
    private Long id;
    private String name;
    private String email;
    private String phone;
    private java.util.Set<Long> schoolIds;
    private Boolean isActive;
}
