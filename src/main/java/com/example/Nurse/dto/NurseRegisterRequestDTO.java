package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor

public class NurseRegisterRequestDTO {
    private String name;
    private String email;
    private String password;
    private Set<Long> schoolIds;
}
