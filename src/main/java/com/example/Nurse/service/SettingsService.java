package com.example.Nurse.service;

import com.example.Nurse.dto.PasswordChangeRequestDTO;
import com.example.Nurse.dto.SettingsDTO;
import com.example.Nurse.entity.Users;
import com.example.Nurse.repository.UserRepository;
import com.example.Nurse.security.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final TwilioService twilioService;

    // Temporary storage for password change MFA
    private final Map<String, PwdMfaData> pwdMfaStorage = new ConcurrentHashMap<>();

    @lombok.Data
    @lombok.AllArgsConstructor
    private static class PwdMfaData {
        private String email;
        private String code;
        private long expiry;
    }

    public SettingsDTO getSettings(HttpServletRequest request) {
        Users user = getCurrentUser(request);
        return SettingsDTO.builder()
                .language(user.getLanguage())
                .theme(user.getTheme())
                .notificationPreferences(user.getNotificationPreferences())
                .mfaEnabled(user.getMfaEnabled())
                .biometricEnabled(user.getBiometricEnabled())
                .build();
    }

    @Transactional
    public SettingsDTO updateSettings(SettingsDTO dto, HttpServletRequest request) {
        Users user = getCurrentUser(request);
        if (dto.getLanguage() != null) user.setLanguage(dto.getLanguage());
        if (dto.getTheme() != null) user.setTheme(dto.getTheme());
        if (dto.getNotificationPreferences() != null) user.setNotificationPreferences(dto.getNotificationPreferences());
        if (dto.getMfaEnabled() != null) user.setMfaEnabled(dto.getMfaEnabled());
        if (dto.getBiometricEnabled() != null) user.setBiometricEnabled(dto.getBiometricEnabled());
        
        userRepository.save(user);
        return getSettings(request);
    }

    public String requestPasswordChange(HttpServletRequest request) {
        Users user = getCurrentUser(request);
        String mfaToken = UUID.randomUUID().toString();
        String otpCode = String.format("%06d", new java.util.Random().nextInt(1000000));

        pwdMfaStorage.put(mfaToken, new PwdMfaData(user.getEmail(), otpCode, System.currentTimeMillis() + 300000));

        if (user.getPhoneNumber() != null && !user.getPhoneNumber().isEmpty()) {
            twilioService.sendMfaCode(user.getPhoneNumber(), otpCode);
        } else {
            System.out.println("PWD CHANGE OTP FOR " + user.getEmail() + ": " + otpCode);
        }

        return mfaToken;
    }

    @Transactional
    public void verifyAndChangePassword(PasswordChangeRequestDTO request, HttpServletRequest httpRequest) {
        PwdMfaData data = pwdMfaStorage.get(request.getMfaToken());
        if (data == null || System.currentTimeMillis() > data.getExpiry()) {
            pwdMfaStorage.remove(request.getMfaToken());
            throw new RuntimeException("MFA session expired or invalid");
        }

        if (!data.getCode().equals(request.getCode())) {
            throw new RuntimeException("Invalid MFA code");
        }

        Users user = userRepository.findByEmail(data.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        
        pwdMfaStorage.remove(request.getMfaToken());
    }

    private Users getCurrentUser(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("No token found");
        }
        String token = authHeader.substring(7);
        String email = jwtUtil.extractEmail(token);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}
