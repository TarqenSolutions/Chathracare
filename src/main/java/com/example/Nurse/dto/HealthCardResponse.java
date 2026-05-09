package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HealthCardResponse {
    private Long id;
    private String cardNumber;
    private String qrCodeData;
    private String qrCodeImage;  // Base64 QR code image
    private LocalDateTime issuedDate;
    private LocalDateTime expiryDate;
    private Boolean isActive;

    // Student info
    private Long studentId;
    private String studentName;
    private String studentSchoolId;
    private String schoolName;

    // Latest health info
    private String bloodGroup;
    private String allergies;
    private String chronicConditions;
}