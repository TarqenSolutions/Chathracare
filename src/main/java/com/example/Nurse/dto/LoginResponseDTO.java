package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponseDTO {
    private String token;
    private String email;
    private String role;
    private Long nurse_id;
    private Set<Long> assignSchoolIds;
    private String name;
    private boolean mfaRequired;
    private String mfaToken;
}
