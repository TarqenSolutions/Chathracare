package com.example.Nurse.controller;

import com.example.Nurse.entity.Nurse;
import com.example.Nurse.entity.School;
import com.example.Nurse.entity.Users;
import com.example.Nurse.repository.NurseRepository;
import com.example.Nurse.repository.SchoolRepository;
import com.example.Nurse.repository.UserRepository;
import com.example.Nurse.security.JwtUtil;
import com.example.Nurse.service.AuditService;
import com.example.Nurse.dto.NurseDTO;
import com.example.Nurse.dto.NurseUpdateRequestDTO;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/nurses")
@RequiredArgsConstructor
public class AdminNurseController {

    private final NurseRepository nurseRepository;
    private final UserRepository userRepository;
    private final SchoolRepository schoolRepository;
    private final JwtUtil jwtUtil;
    private final AuditService auditService;

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<NurseDTO> updateNurse(@PathVariable Long id, @RequestBody NurseUpdateRequestDTO request,
            HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        Nurse nurse = nurseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Nurse not found with id: " + id));

        Optional<Users> userOpt = userRepository.findByNurseId(id);

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            nurse.setName(request.getName());
            if (userOpt.isPresent()) {
                userOpt.get().setName(request.getName());
            }
        }

        if (userOpt.isPresent()) {
            if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
                userOpt.get().setEmail(request.getEmail());
            }
            if (request.getPhone() != null && !request.getPhone().trim().isEmpty()) {
                userOpt.get().setPhoneNumber(request.getPhone());
            }
            userRepository.save(userOpt.get());
        }

        if (request.getSchoolIds() != null) {
            Set<School> schools = new HashSet<>();
            for (Long schoolId : request.getSchoolIds()) {
                School school = schoolRepository.findById(schoolId)
                        .orElseThrow(() -> new RuntimeException("School not found: " + schoolId));
                schools.add(school);
            }
            nurse.setSchools(schools);
        }

        Nurse updated = nurseRepository.save(nurse);
        auditService.logUpdate("Nurse", String.valueOf(updated.getId()), null, updated, httpRequest);

        Set<Long> schoolIds = updated.getSchools().stream().map(School::getId).collect(Collectors.toSet());
        return ResponseEntity.ok(NurseDTO.builder()
                .id(updated.getId())
                .name(updated.getName())
                .email(userOpt.isPresent() ? userOpt.get().getEmail() : null)
                .phone(userOpt.isPresent() ? userOpt.get().getPhoneNumber() : null)
                .schoolIds(schoolIds)
                .build());
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteNurse(@PathVariable Long id, HttpServletRequest request) {
        checkAdminAccess(request);

        Nurse nurse = nurseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Nurse not found with id: " + id));

        // Delete associated user account
        Optional<Users> userOpt = userRepository.findByNurseId(id);
        if (userOpt.isPresent()) {
            userRepository.delete(userOpt.get());
        }

        // Clear relationships
        nurse.getSchools().clear();
        nurseRepository.save(nurse);

        // Delete nurse entity
        nurseRepository.delete(nurse);

        auditService.logDelete("Nurse", String.valueOf(id), nurse, request);

        return ResponseEntity.ok(Map.of("message", "Nurse deleted successfully"));
    }

    private void checkAdminAccess(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            String role = jwtUtil.extractRole(token);
            if (!"ADMIN".equals(role)) {
                throw new RuntimeException("Access denied: Only admins can perform this action");
            }
        } else {
            throw new RuntimeException("No authorization token provided");
        }
    }
}
