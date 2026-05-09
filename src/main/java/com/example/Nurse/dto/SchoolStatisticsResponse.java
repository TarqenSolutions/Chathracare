package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchoolStatisticsResponse {
    private Integer totalSchools;
    private Integer totalNurses;
    private Integer totalActiveStudents;
}