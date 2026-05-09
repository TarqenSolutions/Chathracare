package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettingsDTO {
    private String language;
    private String theme;
    private String notificationPreferences;
    private Boolean mfaEnabled;
    private Boolean biometricEnabled;
}
