package com.example.Nurse.dto;

import lombok.*;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentExistsRequest {
    private String name;
    private String phone;
    private LocalDate dob;
    private String gender;
    private String bloodGroup;
}
