package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchoolDetailResponse {
    private Long schoolId;
    private String schoolName;
    private String address;
    private String principalName;
    private String phoneNumber;
    private String govtRegId;
    private List<AssignedNurse> assignedNurses;
    private Integer totalStudents;
    private Integer activeEnrollments;
    private boolean isScreeningUnlocked;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AssignedNurse {
        private Long nurseId;
        private String nurseName;
        private String email;
        private Boolean isActive;
    }
}