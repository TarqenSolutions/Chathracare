package com.example.Nurse.service;

import com.example.Nurse.dto.*;
import com.example.Nurse.entity.*;
import com.example.Nurse.repository.*;
import com.example.Nurse.security.JwtUtil;
import com.example.Nurse.exception.ResourceNotFoundException;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HealthCardService {

    private final HealthCardRepository healthCardRepository;
    private final StudentRepository studentRepository;
    private final HealthRecordsRepo healthRecordsRepo;
    private final MedicalHistoryRepo medicalHistoryRepo;
    private final EnrollmentRepository enrollmentRepository;
    private final JwtUtil jwtUtil;

    @Value("${frontend.url}")
    private String frontendUrl;

    @Transactional
    public HealthCardResponse generateHealthCard(GenerateHealthCardRequest request, HttpServletRequest httpRequest) {

        checkNurseOrAdminAccess(httpRequest);

        Student student = studentRepository.findById(request.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        HealthCard existingCard = healthCardRepository.findByStudent(student).orElse(null);

        int validityYears = request.getValidityYears() != null ? request.getValidityYears() : 1;
        LocalDateTime expiryDate = LocalDateTime.now().plusYears(validityYears);

        String qrCodeData;

        HealthCard savedCard;
        if (existingCard != null) {
            existingCard.setIsActive(true);
            existingCard.setIssuedDate(LocalDateTime.now());
            existingCard.setExpiryDate(expiryDate);
            existingCard.setIssuedByNurseId(request.getNurseId());
            savedCard = healthCardRepository.save(existingCard);
            qrCodeData = existingCard.getQrCodeData();
        } else {
            String cardNumber = generateCardNumber();
            qrCodeData = UUID.randomUUID().toString();

            HealthCard healthCard = HealthCard.builder()
                    .student(student)
                    .cardNumber(cardNumber)
                    .qrCodeData(qrCodeData)
                    .issuedDate(LocalDateTime.now())
                    .expiryDate(expiryDate)
                    .isActive(true)
                    .issuedByNurseId(request.getNurseId())
                    .build();

            savedCard = healthCardRepository.save(healthCard);
        }

        String fullUrl = frontendUrl + "/medical-history/" + qrCodeData;
        String qrCodeImage = generateQRCodeImage(fullUrl);

        HealthRecords healthRecord = healthRecordsRepo.findByStudent(student).orElse(null);

        String schoolName = null;
        Optional<Enrollment> activeEnrollments = enrollmentRepository.findByStudentAndIsActiveTrue(student);
        if (activeEnrollments.isPresent()) {
            schoolName = activeEnrollments.get().getSchool().getName();
        }

        return HealthCardResponse.builder()
                .id(savedCard.getId())
                .cardNumber(savedCard.getCardNumber())
                .qrCodeData(savedCard.getQrCodeData())
                .qrCodeImage(qrCodeImage)
                .issuedDate(savedCard.getIssuedDate())
                .expiryDate(savedCard.getExpiryDate())
                .isActive(savedCard.getIsActive())
                .studentId(student.getId())
                .studentName(student.getName())
                .studentSchoolId(student.getStudentSchoolId())
                .schoolName(schoolName)
                .bloodGroup(healthRecord != null ? healthRecord.getBloodGroup() : null)
                .allergies(extractAnswer(healthRecord, "ALLERGIES"))
                .chronicConditions(extractAnswer(healthRecord, "CHRONIC_DISEASES"))
                .build();
    }

    public MedicalHistoryResponse scanQRCode(QRCodeScanRequest request) {

        HealthCard healthCard = healthCardRepository.findByQrCodeData(request.getQrCodeData())
                .orElseThrow(() -> new RuntimeException("Invalid QR code"));

        if (!healthCard.getIsActive()) {
            throw new RuntimeException("Health card is deactivated");
        }

        if (healthCard.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Health card has expired");
        }

        Student student = healthCard.getStudent();

        boolean isSchoolIdMatch = student.getStudentSchoolId().equalsIgnoreCase(request.getStudentSchoolId());
        boolean isDobMatch = student.getDob() != null && student.getDob().toString().equals(request.getDob());

        if (!isSchoolIdMatch || !isDobMatch) {
            throw new RuntimeException("Verification failed: Incorrect Student School ID or Date of Birth");
        }

        HealthRecords latestRecord = healthRecordsRepo.findByStudent(student).orElse(null);

        List<MedicalHistory> history = medicalHistoryRepo.findByStudentIdOrderByScreeningDateDesc(student.getId());

        String currentSchool = null;
        Optional<Enrollment> activeEnrollments = enrollmentRepository.findByStudentAndIsActiveTrue(student);
        if (activeEnrollments.isPresent()) {
            currentSchool = activeEnrollments.get().getSchool().getName();
        }

        MedicalHistoryResponse.LatestScreening latestScreening = null;
        if (latestRecord != null) {
            List<MedicalHistoryResponse.LatestScreening.ResponseItem> responses = latestRecord.getResponses().stream()
                    .map(r -> MedicalHistoryResponse.LatestScreening.ResponseItem.builder()
                            .questionText(r.getQuestionText())
                            .answer(r.getAnswer())
                            .build())
                    .collect(Collectors.toList());

            latestScreening = MedicalHistoryResponse.LatestScreening.builder()
                    .date(latestRecord.getLastScreeningDate().toString())
                    .height(latestRecord.getHeight())
                    .weight(latestRecord.getWeight())
                    .bloodPressure(latestRecord.getBloodPressure())
                    .heartRate(latestRecord.getHeartRate())
                    .temperature(latestRecord.getTemperature())
                    .responses(responses)
                    .build();
        }

        List<MedicalHistoryResponse.HistoryRecord> historyRecords = history.stream()
                .map(h -> {
                    List<MedicalHistoryResponse.HistoryRecord.ResponseItem> responses = h.getResponses().stream()
                            .map(r -> MedicalHistoryResponse.HistoryRecord.ResponseItem.builder()
                                    .questionText(r.getQuestionText())
                                    .answer(r.getAnswer())
                                    .build())
                            .collect(Collectors.toList());

                    return MedicalHistoryResponse.HistoryRecord.builder()
                            .date(h.getScreeningDate().toString())
                            .height(h.getHeight())
                            .weight(h.getWeight())
                            .bloodPressure(h.getBloodPressure())
                            .responses(responses)
                            .build();
                })
                .collect(Collectors.toList());

        String emergencyContactName = extractAnswer(latestRecord, "EMERGENCY_CONTACT_NAME");
        String emergencyContactPhone = extractAnswer(latestRecord, "EMERGENCY_CONTACT_PHONE");

        return MedicalHistoryResponse.builder()
                .studentId(student.getId())
                .studentName(student.getName())
                .studentSchoolId(student.getStudentSchoolId())
                .dateOfBirth(student.getDob().toString())
                .bloodGroup(latestRecord != null ? latestRecord.getBloodGroup() : null)
                .currentSchool(currentSchool)
                .latestScreening(latestScreening)
                .medicalHistory(historyRecords)
                .emergencyContactName(emergencyContactName)
                .emergencyContactPhone(emergencyContactPhone)
                .parentName(student.getParent_name())
                .parentPhone(student.getPhone())
                .build();
    }

    public HealthCardResponse getHealthCard(Long studentId, HttpServletRequest httpRequest) {

        checkStudentAccess(studentId, httpRequest);

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        HealthCard healthCard = healthCardRepository.findByStudentAndIsActiveTrue(student)
                .orElse(null);

        if (healthCard == null) {
            return null;
        }

        String fullUrl = frontendUrl + "/medical-history/" + healthCard.getQrCodeData();
        String qrCodeImage = generateQRCodeImage(fullUrl);

        HealthRecords healthRecord = healthRecordsRepo.findByStudent(student).orElse(null);

        String schoolName = null;
        Optional<Enrollment> activeEnrollments = enrollmentRepository.findByStudentAndIsActiveTrue(student);
        if (activeEnrollments.isPresent()) {
            schoolName = activeEnrollments.get().getSchool().getName();
        }

        return HealthCardResponse.builder()
                .id(healthCard.getId())
                .cardNumber(healthCard.getCardNumber())
                .qrCodeData(healthCard.getQrCodeData())
                .qrCodeImage(qrCodeImage)
                .issuedDate(healthCard.getIssuedDate())
                .expiryDate(healthCard.getExpiryDate())
                .isActive(healthCard.getIsActive())
                .studentId(student.getId())
                .studentName(student.getName())
                .studentSchoolId(student.getStudentSchoolId())
                .schoolName(schoolName)
                .bloodGroup(healthRecord != null ? healthRecord.getBloodGroup() : null)
                .allergies(extractAnswer(healthRecord, "ALLERGIES"))
                .chronicConditions(extractAnswer(healthRecord, "CHRONIC_DISEASES"))
                .build();
    }

    private String generateCardNumber() {
        String prefix = "HC";
        String year = String.valueOf(LocalDateTime.now().getYear());
        String random = String.format("%06d", (int) (Math.random() * 1000000));
        return prefix + year + random; // e.g., HC2024123456
    }

    private String generateQRCodeImage(String data) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(data, BarcodeFormat.QR_CODE, 300, 300);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);

            byte[] imageBytes = outputStream.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);

        } catch (Exception e) {
            throw new RuntimeException("Error generating QR code: " + e.getMessage());
        }
    }

    private String extractAnswer(HealthRecords record, String questionCode) {
        if (record == null || record.getResponses() == null) {
            return null;
        }

        return record.getResponses().stream()
                .filter(r -> questionCode.equals(r.getQuestionCode()))
                .map(HealthRecords.ScreeningResponse::getAnswer)
                .findFirst()
                .orElse(null);
    }

    private void checkNurseOrAdminAccess(HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);
        String role = jwtUtil.extractRole(token);

        if (!"ADMIN".equals(role) && !"NURSE".equals(role)) {
            throw new RuntimeException("Access denied: Only admins and nurses can generate health cards");
        }
    }

    private void checkStudentAccess(Long studentId, HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);
        String role = jwtUtil.extractRole(token);

        if ("ADMIN".equals(role)) {
            return;
        }

        if ("STUDENT".equals(role)) {
            Long tokenStudentId = jwtUtil.extractStudentId(token);
            if (!tokenStudentId.equals(studentId)) {
                throw new RuntimeException("Access denied: You can only access your own health card");
            }
            return;
        }

        // Nurse - check school assignment
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        java.util.Set<Long> allowedSchools = jwtUtil.extractSchoolIds(token);
        Optional<Enrollment> activeEnrollments = enrollmentRepository.findByStudentAndIsActiveTrue(student);

        boolean hasAccess = activeEnrollments.stream()
                .anyMatch(enrollment -> allowedSchools.contains(enrollment.getSchool().getId()));

        if (!hasAccess) {
            throw new RuntimeException("Access denied");
        }
    }

    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        throw new RuntimeException("No authorization token provided");
    }
}