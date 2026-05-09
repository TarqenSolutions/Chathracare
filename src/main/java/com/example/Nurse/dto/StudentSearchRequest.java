package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StudentSearchRequest {
    private String name;
    private Long schoolId;
    private String studentClass;
    private String section;
    private String studentId;
    private String gender;
    private String globalSearch;

    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 10;
}
