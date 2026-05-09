package com.example.Nurse.controller;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.Nurse.dto.LoginRequestDTO;
import com.example.Nurse.dto.LoginResponseDTO;
import com.example.Nurse.dto.NurseDTO;
import com.example.Nurse.dto.NurseRegisterRequestDTO;
import com.example.Nurse.dto.SchoolRegistrationRequestDTO;
import com.example.Nurse.dto.StudentLoginRequestDTO;
import com.example.Nurse.dto.StudentLoginResponseDTO;
import com.example.Nurse.dto.MfaVerificationRequestDTO;
import com.example.Nurse.entity.Nurse;
import com.example.Nurse.entity.School;
import com.example.Nurse.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Staff login (Admin/Nurse)
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@RequestBody LoginRequestDTO request) {
        LoginResponseDTO response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * MFA Verification for Admin
     * POST /api/auth/login/verify-mfa
     */
    @PostMapping("/login/verify-mfa")
    public ResponseEntity<?> verifyMfa(@RequestBody MfaVerificationRequestDTO request, HttpServletRequest httpRequest) {
        Object response = authService.verifyMfa(request.getMfaToken(), request.getCode(), httpRequest);
        return ResponseEntity.ok(response);
    }

    /**
     * Student login using student_school_id + DOB
     * POST /api/auth/student/login
     */
    @PostMapping("/student/login")
    public ResponseEntity<StudentLoginResponseDTO> studentLogin(@RequestBody StudentLoginRequestDTO request, HttpServletRequest httpRequest) {
        StudentLoginResponseDTO response = authService.studentLogin(request, httpRequest);
        return ResponseEntity.ok(response);
    }

    /**
     * Register new nurse (Admin only)
     * POST /api/auth/register/nurse
     */
    @PostMapping("/register/nurse")
    public ResponseEntity<?> registerNurse(
            @RequestBody NurseRegisterRequestDTO request,
            HttpServletRequest httpRequest) {

        Nurse nurse = authService.registerNurse(request, httpRequest);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                new RegistrationResponse(
                        "Nurse registered successfully",
                        nurse.getId(),
                        nurse.getName()));
    }

    /**
     * Register new school (Admin only)
     * POST /api/auth/register/school
     */
    @PostMapping("/register/school")
    public ResponseEntity<?> registerSchool(
            @RequestBody SchoolRegistrationRequestDTO request,
            HttpServletRequest httpRequest) {

        School school = authService.registerSchool(request, httpRequest);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                new RegistrationResponse(
                        "School registered successfully",
                        school.getId(),
                        school.getName()));
    }

    /**
     * Get all nurses (Admin only)
     * GET /api/auth/nurses
     */
    @GetMapping("/nurses")
    public ResponseEntity<List<NurseDTO>> getAllNurses() {
        List<NurseDTO> nurses = authService.getAllNurses();
        return ResponseEntity.ok(nurses);
    }

    /**
     * Update nurse school assignments (Admin only)
     * PUT /api/auth/nurse/{id}/assignments
     */
    @PutMapping("/nurse/{id}/assignments")
    public ResponseEntity<?> updateNurseAssignments(
            @PathVariable Long id,
            @RequestBody Set<Long> schoolIds,
            HttpServletRequest httpRequest) {

        Nurse nurse = authService.updateNurseAssignments(id, schoolIds, httpRequest);

        return ResponseEntity.ok(new RegistrationResponse(
                "Nurse assignments updated successfully",
                nurse.getId(),
                nurse.getName()));
    }

    // Response wrapper
    record RegistrationResponse(String message, Long id, String name) {
    }

    /**
     * Logout - deactivate the user's active session
     * POST /api/auth/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest httpRequest) {
        try {
            authService.logout(httpRequest);
            return ResponseEntity.ok(java.util.Map.of("message", "Logged out successfully"));
        } catch (Exception e) {
            return ResponseEntity.ok(java.util.Map.of("message", "Logged out"));
        }
    }
}