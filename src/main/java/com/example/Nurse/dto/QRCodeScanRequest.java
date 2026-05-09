package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QRCodeScanRequest {
    private String qrCodeData; // Scanned data from QR code
    private String studentSchoolId; // Input for verification
    private String dob; // Input for verification
}