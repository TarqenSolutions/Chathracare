package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StudentRegisterRequest {
    private Long nurseId;
    private Long schoolId;
    private String phone;
    private String name;
    private LocalDate dob;
    private String bloodGroup;
    private String parent_name;
    private String address;
    private String studentClass;
    private String section;
    private String gender;

}
