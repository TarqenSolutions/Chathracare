package com.example.Nurse.dto;

import lombok.Data;
import java.util.Set;

@Data
public class NurseUpdateRequestDTO {
    private String name;
    private String email;
    private String phone;
    private Set<Long> schoolIds;
}
