package com.example.Nurse.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.Nurse.dto.LoginRequestDTO;
import com.example.Nurse.dto.LoginResponseDTO;
import com.example.Nurse.dto.NurseDTO;
import com.example.Nurse.dto.NurseRegisterRequestDTO;
import com.example.Nurse.dto.SchoolRegistrationRequestDTO;
import com.example.Nurse.dto.StudentLoginRequestDTO;
import com.example.Nurse.dto.StudentLoginResponseDTO;
import com.example.Nurse.entity.Enrollment;
import com.example.Nurse.entity.Nurse;
import com.example.Nurse.entity.School;
import com.example.Nurse.entity.Student;
import com.example.Nurse.entity.Users;
import com.example.Nurse.exception.ConflictException;
import com.example.Nurse.exception.ResourceNotFoundException;
import com.example.Nurse.repository.EnrollmentRepository;
import com.example.Nurse.repository.NurseRepository;
import com.example.Nurse.repository.SchoolRepository;
import com.example.Nurse.repository.StudentRepository;
import com.example.Nurse.repository.UserRepository;
import com.example.Nurse.security.JwtUtil;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final NurseRepository nurseRepository;
    private final SchoolRepository schoolRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TwilioService twilioService;
    private final AuditService auditService;
    private final ActiveSessionService activeSessionService;

    // Temporary storage for MFA codes (In a real app, use Redis or DB with expiry)
    private final java.util.Map<String, MfaData> mfaStorage = new java.util.concurrent.ConcurrentHashMap<>();

    // Storage for tracking failed login attempts
    private final java.util.Map<String, FailedAttemptData> failedAttemptsStore = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int MAX_FAILED_ATTEMPTS = 4;
    private static final long LOCKOUT_DURATION_MS = 30 * 60 * 1000; // 30 minutes

    @lombok.Data
    @lombok.AllArgsConstructor
    private static class FailedAttemptData {
        private int count;
        private long lockoutEndTime;
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    private static class MfaData {
        private String identifier; // email or studentSchoolId
        private String role; // ADMIN, NURSE, STUDENT
        private String code;
        private long expiry;
    }

    private void handleFailedAttempt(String email) {
        if (email == null || email.isEmpty()) return;
        FailedAttemptData data = failedAttemptsStore.computeIfAbsent(email, k -> new FailedAttemptData(0, 0));
        data.setCount(data.getCount() + 1);
        if (data.getCount() >= MAX_FAILED_ATTEMPTS) {
            data.setLockoutEndTime(System.currentTimeMillis() + LOCKOUT_DURATION_MS);
            throw new RuntimeException("Account locked for 30 minutes due to 4 consecutive failed login attempts.");
        }
    }

    @Transactional(readOnly = true)
    public LoginResponseDTO login(LoginRequestDTO loginRequestDTO) {
        String email = loginRequestDTO.getEmail();
        
        if (email != null) {
            FailedAttemptData attempts = failedAttemptsStore.get(email);
            if (attempts != null) {
                if (attempts.getLockoutEndTime() > System.currentTimeMillis()) {
                    long remainingMinutes = (attempts.getLockoutEndTime() - System.currentTimeMillis()) / 60000;
                    throw new RuntimeException("Account locked: To protect your data, access is disabled for "+(remainingMinutes > 0 ? remainingMinutes : 1)+" minutes after 4 failed attempts.");
                } else if (attempts.getLockoutEndTime() > 0) {
                    failedAttemptsStore.remove(email); // Pardon user if 30 mins passed
                }
            }
        }

        Users users = userRepository.findByEmail(email).orElse(null);

        if (users == null) {
            handleFailedAttempt(email);
            throw new RuntimeException("Invalid username or password");
        }

        if (!users.getIsActive()) {
            throw new RuntimeException("Your account has been deactivated");
        }

        if (!passwordEncoder.matches(loginRequestDTO.getPassword(), users.getPassword())) {
            handleFailedAttempt(email);
            throw new RuntimeException("Invalid username or password");
        }

        // Successfully authenticated - Wipe slate clean
        if (email != null) {
            failedAttemptsStore.remove(email);
        }

        // All staff logins (ADMIN and NURSE) now require MFA
        String mfaToken = java.util.UUID.randomUUID().toString();
        String otpCode = String.format("%06d", new java.util.Random().nextInt(1000000));
        String roleStr = users.getRole().toString();

        mfaStorage.put(mfaToken, new MfaData(users.getEmail(), roleStr, otpCode, System.currentTimeMillis() + 300000));

        if (users.getPhoneNumber() != null && !users.getPhoneNumber().isEmpty()) {
            try {
                twilioService.sendMfaCode(users.getPhoneNumber(), otpCode);
            } catch (Exception e) {
                System.err.println("MFA SEND ERROR: " + e.getMessage());
                System.out.println("OTP FOR LOGIN: " + otpCode);
            }
        } else {
            System.out.println("NO PHONE NUMBER SET for user: " + users.getEmail());
            System.out.println("OTP FOR LOGIN: " + otpCode);
        }

        return LoginResponseDTO.builder()
                .email(users.getEmail())
                .name(users.getName())
                .role(roleStr)
                .mfaRequired(true)
                .mfaToken(mfaToken)
                .build();
    }

    public Object verifyMfa(String mfaToken, String code, HttpServletRequest httpRequest) {
        MfaData data = mfaStorage.get(mfaToken);
        if (data == null || System.currentTimeMillis() > data.getExpiry()) {
            mfaStorage.remove(mfaToken);
            throw new RuntimeException("MFA session expired or invalid");
        }

        if (!data.getCode().equals(code)) {
            throw new RuntimeException("Invalid MFA code");
        }

        mfaStorage.remove(mfaToken);
        String clientIp = getClientIpAddress(httpRequest);

        if ("STUDENT".equals(data.getRole())) {
            Student student = studentRepository.findByStudentSchoolId(data.getIdentifier())
                    .orElseThrow(() -> new RuntimeException("Student not found"));

            Optional<Enrollment> activeEnrollment = enrollmentRepository.findByStudentAndIsActiveTrue(student);
            Long currentSchoolId = activeEnrollment.map(e -> e.getSchool().getId()).orElse(null);

            String token = jwtUtil.generateStudentToken(
                    student.getStudentSchoolId(),
                    student.getId(),
                    currentSchoolId);

            // Record student session
            try {
                String deviceDetails = httpRequest.getHeader("User-Agent");
                activeSessionService.recordStudentLogin(
                        student.getStudentSchoolId(),
                        student.getName(),
                        student.getId(),
                        clientIp,
                        deviceDetails,
                        token.substring(0, Math.min(token.length(), 50))
                );
            } catch (Exception e) {
                System.err.println("Failed to record student session: " + e.getMessage());
            }

            return StudentLoginResponseDTO.builder()
                    .token(token)
                    .studentId(student.getId())
                    .studentSchoolId(student.getStudentSchoolId())
                    .name(student.getName())
                    .role("STUDENT")
                    .currentSchoolId(currentSchoolId)
                    .build();
        } else {
            Users users = userRepository.findByEmail(data.getIdentifier())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            String token;
            Set<Long> schoolIds = null;
            Long nurseId = users.getNurseId();

            if ("NURSE".equals(data.getRole())) {
                Nurse nurse = nurseRepository.findById(nurseId)
                        .orElseThrow(() -> new RuntimeException("Nurse details not found"));
                schoolIds = nurse.getSchools().stream().map(School::getId).collect(Collectors.toSet());
                token = jwtUtil.generateToken(users.getEmail(), "NURSE", nurse.getId(), schoolIds);
            } else {
                token = jwtUtil.generateToken(users.getEmail(), "ADMIN", null, null);
            }

            // Record staff session
            try {
                String deviceDetails = httpRequest.getHeader("User-Agent");
                activeSessionService.recordStaffLogin(
                        users.getEmail(),
                        users.getName(),
                        data.getRole(),
                        nurseId,
                        clientIp,
                        deviceDetails,
                        token.substring(0, Math.min(token.length(), 50))
                );
            } catch (Exception e) {
                System.err.println("Failed to record staff session: " + e.getMessage());
            }

            return LoginResponseDTO.builder()
                    .token(token)
                    .email(users.getEmail())
                    .name(users.getName())
                    .role(data.getRole())
                    .nurse_id(nurseId)
                    .assignSchoolIds(schoolIds)
                    .build();
        }
    }

    /**
     * Logout: deactivate the user's active session
     */
    @Transactional
    public void logout(HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);
        String role = jwtUtil.extractRole(token);

        if ("STUDENT".equals(role)) {
            String studentSchoolId = jwtUtil.extractEmail(token); // subject is studentSchoolId for students
            activeSessionService.endAllSessionsForUser(studentSchoolId);
        } else {
            String email = jwtUtil.extractEmail(token);
            activeSessionService.endAllSessionsForUser(email);
        }
    }

    @Transactional
    public Nurse registerNurse(NurseRegisterRequestDTO request, HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new RuntimeException("Name is required");
        }
        if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new RuntimeException("Email is required");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new RuntimeException("Password must be at least 6 characters");
        }

        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ConflictException("Email already registered: " + request.getEmail());
        }

        Nurse nurse = Nurse.builder()
                .name(request.getName())
                .schools(new HashSet<>())
                .build();

        if (request.getSchoolIds() != null && !request.getSchoolIds().isEmpty()) {
            Set<School> schools = new HashSet<>();
            for (Long schoolId : request.getSchoolIds()) {
                School school = schoolRepository.findById(schoolId)
                        .orElseThrow(() -> new ResourceNotFoundException("School ID " + schoolId + " not found"));
                schools.add(school);
            }
            nurse.setSchools(schools);
        }

        Nurse savedNurse = nurseRepository.save(nurse);

        Users user = Users.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Users.Role.NURSE)
                .nurseId(savedNurse.getId())
                .isActive(true)
                .name(request.getName())
                .build();

        userRepository.save(user);
        auditService.logCreate("Nurse", String.valueOf(savedNurse.getId()), savedNurse, httpRequest);
        return savedNurse;
    }

    @Transactional
    public School registerSchool(SchoolRegistrationRequestDTO request, HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        // FIX: Added input validation
        if (request.getSchoolName() == null || request.getSchoolName().trim().isEmpty()) {
            throw new RuntimeException("School name is required");
        }
        if (request.getGovtRegId() == null || request.getGovtRegId().trim().isEmpty()) {
            throw new RuntimeException("Government Registration ID is required");
        }

        if (schoolRepository.findByGovtRegId(request.getGovtRegId()).isPresent()) {
            throw new RuntimeException("School with this Government Registration ID already exists");
        }

        School school = School.builder()
                .name(request.getSchoolName())
                .address(request.getAddress())
                .principalName(request.getPrincipalName())
                .phoneNumber(request.getPhoneNumber())
                .govtRegId(request.getGovtRegId())
                .nurses(new HashSet<>())
                .build();

        School saved = schoolRepository.save(school);
        auditService.logCreate("School", String.valueOf(saved.getId()), saved, httpRequest);
        return saved;
    }

    @Transactional(readOnly = true)
    public StudentLoginResponseDTO studentLogin(StudentLoginRequestDTO request, HttpServletRequest httpRequest) {
        Student student = studentRepository.findByStudentSchoolId(request.getStudentSchoolId())
                .orElseThrow(() -> new RuntimeException("Invalid student ID or date of birth"));

        LocalDate enteredDob;
        try {
            enteredDob = LocalDate.parse(request.getDob(), DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception e) {
            throw new RuntimeException("Invalid date format. Use YYYY-MM-DD");
        }

        if (!student.getDob().equals(enteredDob)) {
            throw new RuntimeException("Invalid student ID or date of birth");
        }

        Optional<Enrollment> activeEnrollment = enrollmentRepository.findByStudentAndIsActiveTrue(student);

        Long currentSchoolId = null;
        if (activeEnrollment.isPresent()) {
            currentSchoolId = activeEnrollment.get().getSchool().getId();
        }

        if (student.getPhone() != null && !student.getPhone().isEmpty()) {
            String mfaToken = java.util.UUID.randomUUID().toString();
            String otpCode = String.format("%06d", new java.util.Random().nextInt(1000000));

            mfaStorage.put(mfaToken,
                    new MfaData(student.getStudentSchoolId(), "STUDENT", otpCode, System.currentTimeMillis() + 300000));

            try {
                twilioService.sendMfaCode(student.getPhone(), otpCode);
            } catch (Exception e) {
                System.err.println("STUDENT MFA SEND ERROR: " + e.getMessage());
                System.out.println("OTP FOR STUDENT LOGIN: " + otpCode);
            }

            return StudentLoginResponseDTO.builder()
                    .studentSchoolId(student.getStudentSchoolId())
                    .name(student.getName())
                    .role("STUDENT")
                    .mfaRequired(true)
                    .mfaToken(mfaToken)
                    .build();
        }

        String token = jwtUtil.generateStudentToken(
                student.getStudentSchoolId(),
                student.getId(),
                currentSchoolId);

        // Record direct student login session (no MFA)
        String clientIp = getClientIpAddress(httpRequest);
        try {
            String deviceDetails = httpRequest.getHeader("User-Agent");
            activeSessionService.recordStudentLogin(
                    student.getStudentSchoolId(),
                    student.getName(),
                    student.getId(),
                    clientIp,
                    deviceDetails,
                    token.substring(0, Math.min(token.length(), 50))
            );
        } catch (Exception e) {
            System.err.println("Failed to record student session: " + e.getMessage());
        }

        return StudentLoginResponseDTO.builder()
                .token(token)
                .studentId(student.getId())
                .studentSchoolId(student.getStudentSchoolId())
                .name(student.getName())
                .role("STUDENT")
                .currentSchoolId(currentSchoolId)
                .build();
    }

    @Transactional(readOnly = true)
    public List<NurseDTO> getAllNurses() {
        List<Nurse> nurses = nurseRepository.findAll();

        return nurses.stream()
                .map(nurse -> {
                    Set<Long> schoolIds = nurse.getSchools().stream()
                            .map(School::getId)
                            .collect(Collectors.toSet());

                    Users userOpt = userRepository.findByNurseId(nurse.getId()).orElse(null);
                    String email = userOpt != null ? userOpt.getEmail() : null;
                    String phone = userOpt != null ? userOpt.getPhoneNumber() : null;
                    Boolean isActive = userOpt != null ? userOpt.getIsActive() : true;

                    return NurseDTO.builder()
                            .id(nurse.getId())
                            .name(nurse.getName())
                            .email(email)
                            .phone(phone)
                            .schoolIds(schoolIds)
                            .isActive(isActive)
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public Nurse updateNurseAssignments(Long nurseId, Set<Long> schoolIds, HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        Nurse nurse = nurseRepository.findById(nurseId)
                .orElseThrow(() -> new RuntimeException("Nurse not found with id: " + nurseId));

        Set<School> oldSchools = new java.util.HashSet<>(nurse.getSchools());
        String oldAssignment = oldSchools.stream().map(s -> String.valueOf(s.getId())).sorted()
                .collect(Collectors.joining(","));

        Set<School> schools = new HashSet<>();
        if (schoolIds != null) {
            for (Long schoolId : schoolIds) {
                School school = schoolRepository.findById(schoolId)
                        .orElseThrow(() -> new RuntimeException("School not found: " + schoolId));
                schools.add(school);
            }
        }

        nurse.setSchools(schools);
        Nurse updated = nurseRepository.save(nurse);
        String newAssignment = schools.stream().map(s -> String.valueOf(s.getId())).sorted()
                .collect(Collectors.joining(","));
        auditService.logFieldChange("Nurse", String.valueOf(nurseId), "schoolIds", oldAssignment, newAssignment,
                httpRequest);
        return updated;
    }

    private void checkAdminAccess(HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);
        String role = jwtUtil.extractRole(token);

        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("Access denied: Only admins can perform this action");
        }
    }

    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        throw new RuntimeException("No authorization token provided");
    }

    private String getClientIpAddress(HttpServletRequest request) {
        if (request == null) return "unknown";
        
        String[] headers = {
            "X-Forwarded-For",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP",
            "HTTP_X_FORWARDED_FOR",
            "HTTP_X_FORWARDED",
            "HTTP_X_CLUSTER_CLIENT_IP",
            "HTTP_CLIENT_IP",
            "HTTP_FORWARDED_FOR",
            "HTTP_FORWARDED",
            "HTTP_VIA",
            "REMOTE_ADDR",
            "X-Real-IP"
        };

        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // If there are multiple IPs (comma separated), take the first one
                return ip.split(",")[0].trim();
            }
        }

        String remoteAddr = request.getRemoteAddr();
        
        // If loopback address, try to get the machine's local network IP
        if ("0:0:0:0:0:0:0:1".equals(remoteAddr) || "127.0.0.1".equals(remoteAddr)) {
            try {
                java.net.InetAddress localHost = java.net.InetAddress.getLocalHost();
                return localHost.getHostAddress();
            } catch (java.net.UnknownHostException e) {
                return "127.0.0.1";
            }
        }
        
        return remoteAddr;
    }
}