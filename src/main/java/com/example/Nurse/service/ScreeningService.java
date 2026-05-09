package com.example.Nurse.service;

import com.example.Nurse.dto.*;
import com.example.Nurse.entity.*;
import com.example.Nurse.exception.ResourceNotFoundException;
import com.example.Nurse.repository.*;
import com.example.Nurse.security.JwtUtil;
import com.example.Nurse.service.AuditService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScreeningService {

        private final ScreeningQuestionRepository screeningQuestionRepository;
        private final HealthRecordsRepo healthRecordsRepo;
        private final MedicalHistoryRepo medicalHistoryRepo;
        private final StudentRepository studentRepository;
        private final EnrollmentRepository enrollmentRepository;
        private final ScreeningSessionRepository screeningSessionRepository;
        private final TwilioService twilioService;
        private final JwtUtil jwtUtil;
        private final AuditService auditService;

        /**
         * Check if an existing health record belongs to an OLDER session.
         * If the session was created AFTER the record's last screening date,
         * the record is from an old screening cycle and should be archived.
         */
        private boolean isNewSession(HealthRecords record, String sessionToken) {
                if (sessionToken == null || sessionToken.isBlank()) return false;
                if (record == null || record.getLastScreeningDate() == null) return false;

                // If the record was already updated today, it is NEVER a new session.
                if (record.getLastScreeningDate().equals(LocalDate.now())) {
                        return false;
                }

                Optional<ScreeningSession> sessionOpt = screeningSessionRepository.findBySessionToken(sessionToken);
                if (sessionOpt.isEmpty()) return false;

                ScreeningSession session = sessionOpt.get();
                LocalDate sessionDate = session.getCreatedAt().toLocalDate();
                // If the session was created strictly AFTER the record's last screening, it's a new cycle
                return sessionDate.isAfter(record.getLastScreeningDate());
        }

        public List<QuestionResponse> getActiveQuestions() {
                return screeningQuestionRepository.findByIsActiveTrueOrderByDisplayOrder().stream()
                                .map(q -> QuestionResponse.builder()
                                                .id(q.getId())
                                                .questionText(q.getQuestionText())
                                                .code(q.getCode())
                                                .questionType(q.getQuestionType().name())
                                                .category(q.getCategory())
                                                .options(q.getOptions())
                                                .displayOrder(q.getDisplayOrder())
                                                .build())
                                .collect(Collectors.toList());
        }

        @Transactional
        public HealthRecords submitScreening(ScreeningSubmissionRequest request, HttpServletRequest httpRequest) {
                checkStudentAccess(request.getStudentId());

                Student student = studentRepository.findById(request.getStudentId())
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Student not found with id=" + request.getStudentId()));

                // --- Lock Enforcement ---
                Enrollment activeEnrollment = enrollmentRepository.findByStudentAndIsActiveTrue(student)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "No active enrollment found for student id=" + student.getId()));

                if (!activeEnrollment.getSchool().isScreeningUnlocked()) {
                        log.warn("Submission blocked: School '{}' (id={}) is locked for screening",
                                        activeEnrollment.getSchool().getName(), activeEnrollment.getSchool().getId());
                        throw new AccessDeniedException("Screening for " + activeEnrollment.getSchool().getName()
                                        + " is currently locked by administration.");
                }

                List<ScreeningQuestion> allQuestions = screeningQuestionRepository
                                .findByIsActiveTrueOrderByDisplayOrder();
                List<HealthRecords.ScreeningResponse> responses = buildResponsesFromAnswers(request.getAnswers(),
                                allQuestions);

                HealthRecords existingRecord = healthRecordsRepo.findByStudent(student).orElse(null);

                if (existingRecord != null) {
                        // snapshot old state for diff
                        HealthRecords oldSnapshot = copyRecord(existingRecord);
                        
                        // ONLY archive if the record is from a previous day
                        if (existingRecord.getLastScreeningDate() == null || 
                            existingRecord.getLastScreeningDate().isBefore(LocalDate.now())) {
                                archiveToHistory(existingRecord);
                        } else {
                                log.info("Record for student {} was already updated today. Not archiving to history.", student.getId());
                        }
                        
                        existingRecord.setHeight(request.getHeight());
                        existingRecord.setWeight(request.getWeight());
                        existingRecord.setBloodPressure(request.getBloodPressure());
                        existingRecord.setHeartRate(request.getHeartRate());
                        existingRecord.setTemperature(request.getTemperature());
                        existingRecord.setBloodGroup(request.getBloodGroup());
                        existingRecord.setResponses(responses);
                        existingRecord.setLastScreeningDate(LocalDate.now());
                        existingRecord.setRecordedByNurseId(request.getNurseId());
                        existingRecord.setUpdatedAt(LocalDate.now());
                        HealthRecords saved = healthRecordsRepo.save(existingRecord);
                        auditService.logUpdate("HealthRecord", String.valueOf(saved.getId()), oldSnapshot, saved,
                                        httpRequest);
                        notifyParentOfScreening(student);
                        return saved;
                }

                HealthRecords newRecord = HealthRecords.builder()
                                .student(student)
                                .height(request.getHeight())
                                .weight(request.getWeight())
                                .bloodPressure(request.getBloodPressure())
                                .heartRate(request.getHeartRate())
                                .temperature(request.getTemperature())
                                .bloodGroup(request.getBloodGroup())
                                .responses(responses)
                                .lastScreeningDate(LocalDate.now())
                                .recordedByNurseId(request.getNurseId())
                                .createdAt(LocalDate.now())
                                .updatedAt(LocalDate.now())
                                .build();

                HealthRecords saved = healthRecordsRepo.save(newRecord);
                auditService.logCreate("HealthRecord", String.valueOf(saved.getId()), saved, httpRequest);
                notifyParentOfScreening(student);
                return saved;
        }

        /**
         * Session-aware screening data retrieval.
         * If a session token is provided and the session is newer than the existing record,
         * return null so the frontend shows a fresh (blank) form.
         */
        @Transactional(readOnly = true)
        public ScreeningDataResponse getScreeningData(Long studentId, String sessionToken) {
                checkStudentAccess(studentId);

                Optional<HealthRecords> recordOpt = healthRecordsRepo.findByStudentId(studentId);
                
                if (recordOpt.isEmpty()) {
                        return null;
                }

                HealthRecords record = recordOpt.get();

                // If a session token was provided and the session is NEWER than the record,
                // return null so the doctor gets a blank form for this new screening cycle
                if (isNewSession(record, sessionToken)) {
                        return null;
                }

                List<ScreeningDataResponse.ResponseItem> responseItems = record.getResponses().stream()
                                .map(this::toResponseItem)
                                .collect(Collectors.toList());

                return ScreeningDataResponse.builder()
                                .id(record.getId())
                                .studentId(studentId)
                                .studentName(record.getStudent() != null ? record.getStudent().getName() : null)
                                .height(record.getHeight())
                                .weight(record.getWeight())
                                .bloodPressure(record.getBloodPressure())
                                .heartRate(record.getHeartRate())
                                .temperature(record.getTemperature())
                                .bloodGroup(record.getBloodGroup())
                                .responses(responseItems)
                                .lastScreeningDate(
                                                record.getLastScreeningDate() != null
                                                                ? record.getLastScreeningDate().toString()
                                                                : null)
                                .recordedByNurseId(record.getRecordedByNurseId())
                                .build();
        }

        /**
         * Get all latest screening records for a specific school.
         */
        @Transactional(readOnly = true)
        public List<ScreeningDataResponse> getLatestScreeningsBySchool(Long schoolId) {
                List<HealthRecords> records = healthRecordsRepo.findLatestBySchool(schoolId);
                return records.stream()
                                .map(record -> {
                                        List<ScreeningDataResponse.ResponseItem> responseItems = record.getResponses()
                                                        .stream()
                                                        .map(this::toResponseItem)
                                                        .collect(Collectors.toList());

                                        return ScreeningDataResponse.builder()
                                                        .id(record.getId())
                                                        .studentId(record.getStudent().getId())
                                                        .studentName(record.getStudent().getName())
                                                        .studentSchoolId(record.getStudent().getStudentSchoolId())
                                                        .height(record.getHeight())
                                                        .weight(record.getWeight())
                                                        .bloodPressure(record.getBloodPressure())
                                                        .heartRate(record.getHeartRate())
                                                        .temperature(record.getTemperature())
                                                        .bloodGroup(record.getBloodGroup())
                                                        .responses(responseItems)
                                                        .lastScreeningDate(
                                                                        record.getLastScreeningDate() != null
                                                                                        ? record.getLastScreeningDate()
                                                                                                        .toString()
                                                                                        : null)
                                                        .recordedByNurseId(record.getRecordedByNurseId())
                                                        .build();
                                })
                                .collect(Collectors.toList());
        }

        /**
         * Get the count of today's screenings across all schools assigned to the nurse.
         */
        @Transactional(readOnly = true)
        public long countTodayScreeningsForNurse(HttpServletRequest httpRequest) {
                String token = extractToken(httpRequest);
                String role = jwtUtil.extractRole(token);

                if ("ADMIN".equals(role)) {
                        // Dashboard global count for ADMIN
                        return healthRecordsRepo.countBySchoolsAndDate(
                                        enrollmentRepository.findAll().stream()
                                                        .map(e -> e.getSchool().getId())
                                                        .distinct()
                                                        .collect(Collectors.toSet()),
                                        LocalDate.now());
                }

                Set<Long> allowedSchools = jwtUtil.extractSchoolIds(token);
                if (allowedSchools == null || allowedSchools.isEmpty()) {
                        return 0;
                }

                return healthRecordsRepo.countBySchoolsAndDate(allowedSchools, LocalDate.now());
        }

        private String extractToken(HttpServletRequest request) {
                String authHeader = request.getHeader("Authorization");
                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                        return authHeader.substring(7);
                }
                return null;
        }

        // ── Get screening history ────────────────────────────────────────────────

        @Transactional(readOnly = true)
        public List<ScreeningDataResponse> getScreeningHistory(Long studentId) {
                checkStudentAccess(studentId);

                Student student = studentRepository.findById(studentId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Student not found with id=" + studentId));

                log.debug("Fetching screening history for student id={}", studentId);

                List<MedicalHistory> historyList = medicalHistoryRepo
                                .findByStudentIdOrderByScreeningDateDesc(studentId);

                log.debug("Found {} history records for student id={}", historyList.size(), studentId);

                // Map all history records — responses are already loaded (part of the same
                // entity),
                // no additional queries fired per record = no N+1
                return historyList.stream()
                                .map(history -> {
                                        List<HealthRecords.ScreeningResponse> rawResponses = history
                                                        .getResponses() != null
                                                                        ? history.getResponses()
                                                                        : Collections.emptyList();

                                        List<ScreeningDataResponse.ResponseItem> responseItems = rawResponses.stream()
                                                        .map(this::toResponseItem)
                                                        .collect(Collectors.toList());

                                        return ScreeningDataResponse.builder()
                                                        .id(history.getId())
                                                        .studentId(studentId)
                                                        .studentName(student.getName())
                                                        .height(history.getHeight())
                                                        .weight(history.getWeight())
                                                        .bloodPressure(history.getBloodPressure())
                                                        .heartRate(history.getHeartRate())
                                                        .temperature(history.getTemperature())
                                                        .bloodGroup(history.getBloodGroup())
                                                        .responses(responseItems)
                                                        .lastScreeningDate(
                                                                        history.getScreeningDate() != null
                                                                                        ? history.getScreeningDate()
                                                                                                        .toString()
                                                                                        : null)
                                                        .archivedAt(history.getArchivedAt() != null
                                                                        ? history.getArchivedAt().toString()
                                                                        : null)
                                                        .recordedByNurseId(history.getRecordedByNurseId())
                                                        .build();
                                })
                                .collect(Collectors.toList());
        }

        /**
         * Authorisation check using SecurityContextHolder — no HttpServletRequest
         * needed.
         *
         * Rules:
         * ADMIN → always allowed
         * STUDENT → only their own records (studentId claim must match)
         * NURSE → only students enrolled in their assigned schools (schoolIds claim)
         *
         * The JWT token is still read here for STUDENT/NURSE because the custom claims
         * (studentId, schoolIds) are not part of standard Spring Security — they live
         * only in the JWT. The filter already validated the token; we just read claims.
         */
        private void checkStudentAccess(Long studentId) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                String role = auth.getAuthorities().stream()
                                .map(a -> a.getAuthority().replace("ROLE_", ""))
                                .findFirst()
                                .orElseThrow(() -> new AccessDeniedException("No role found in token"));

                if ("ADMIN".equals(role)) {
                        return;
                }

                // Retrieve the raw token from the principal name (email/studentSchoolId set by
                // filter)
                // We need custom claims — extract them from JwtUtil using the principal as the
                // subject
                String subject = auth.getName(); // email for NURSE/ADMIN, studentSchoolId for STUDENT

                if ("STUDENT".equals(role)) {
                        // Re-validate using the token stored as credentials by the filter
                        // Safer: compare the studentId from the token against the requested studentId
                        Object credentials = auth.getCredentials();
                        if (credentials instanceof String token) {
                                Long tokenStudentId = jwtUtil.extractStudentId(token);
                                if (tokenStudentId == null || !tokenStudentId.equals(studentId)) {
                                        throw new AccessDeniedException("You can only access your own records");
                                }
                        }
                        return;
                }

                // NURSE — check school assignment via token schoolIds claim
                if ("NURSE".equals(role)) {
                        Object credentials = auth.getCredentials();
                        if (!(credentials instanceof String token)) {
                                throw new AccessDeniedException("Unable to verify nurse school access");
                        }

                        Set<Long> allowedSchools = jwtUtil.extractSchoolIds(token);
                        if (allowedSchools == null || allowedSchools.isEmpty()) {
                                throw new AccessDeniedException("Nurse has no assigned schools");
                        }

                        // Single query — fetch the active enrollment for this student
                        Student student = studentRepository.findById(studentId)
                                        .orElseThrow(() -> new ResourceNotFoundException(
                                                        "Student not found with id=" + studentId));

                        // N+1 fix: findByStudentAndIsActiveTrue returns a single Optional<Enrollment>,
                        // not a list — one query, not one per enrollment
                        Optional<Enrollment> activeEnrollment = enrollmentRepository
                                        .findByStudentAndIsActiveTrue(student);

                        boolean hasAccess = activeEnrollment
                                        .map(e -> allowedSchools.contains(e.getSchool().getId()))
                                        .orElse(false);

                        if (!hasAccess) {
                                throw new AccessDeniedException("Student is not enrolled in your assigned schools");
                        }
                        return;
                }

                throw new AccessDeniedException("Unknown role: " + role);
        }

        /**
         * Backend controls the JSONB structure — frontend only sends answers map.
         */
        private List<HealthRecords.ScreeningResponse> buildResponsesFromAnswers(
                        Map<String, String> answers,
                        List<ScreeningQuestion> questions) {

                if (answers == null || answers.isEmpty()) {
                        return Collections.emptyList();
                }

                List<HealthRecords.ScreeningResponse> responses = new ArrayList<>();
                for (ScreeningQuestion question : questions) {
                        String key = String.valueOf(question.getId());
                        if (answers.containsKey(key)) {
                                responses.add(HealthRecords.ScreeningResponse.builder()
                                                .questionId(question.getId())
                                                .questionText(question.getQuestionText())
                                                .questionCode(question.getCode())
                                                .answer(answers.get(key))
                                                .answeredAt(LocalDate.now().toString())
                                                .build());
                        }
                }
                return responses;
        }

        @Transactional
        public HealthRecords updateCurrentHealthRecord(Long studentId, UpdateHealthRecordRequest request) {
                checkStudentAccess(studentId);

                Student student = studentRepository.findById(studentId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Student not found with id=" + studentId));

                Optional<HealthRecords> existingRecordOpt = healthRecordsRepo.findByStudent(student);
                HealthRecords currentRecord;
                HealthRecords oldSnapshot = null;

                if (existingRecordOpt.isPresent()) {
                        HealthRecords existing = existingRecordOpt.get();

                        // Check: is this a NEW screening session (e.g. 6 months later)?
                        if (isNewSession(existing, request.getSessionToken())) {
                                // Archive the old record to medical history
                                archiveToHistory(existing);
                                log.info("Archived old screening record (id={}) for student {} — new session detected (token={})",
                                        existing.getId(), studentId, request.getSessionToken());

                                // Wipe the existing record to start fresh (reuse the same DB row)
                                existing.setHeight(null);
                                existing.setWeight(null);
                                existing.setBloodPressure(null);
                                existing.setHeartRate(null);
                                existing.setTemperature(null);
                                existing.setBloodGroup(null);
                                existing.setResponses(new ArrayList<>());
                                existing.setCreatedAt(LocalDate.now());
                                currentRecord = existing;
                                // oldSnapshot stays null so we log a "create" not an "update"
                        } else {
                                // Same session cycle — normal edit
                                currentRecord = existing;
                                oldSnapshot = copyRecord(currentRecord);
                        }
                } else {
                        // No record at all — first ever screening for this student
                        currentRecord = HealthRecords.builder()
                                        .student(student)
                                        .createdAt(LocalDate.now())
                                        .responses(new ArrayList<>())
                                        .build();
                }

                // Update physical measurements (only if provided)
                if (request.getHeight() != null)
                        currentRecord.setHeight(request.getHeight());
                if (request.getWeight() != null)
                        currentRecord.setWeight(request.getWeight());
                if (request.getBloodPressure() != null && !request.getBloodPressure().trim().isEmpty()) {
                        currentRecord.setBloodPressure(request.getBloodPressure());
                }
                if (request.getHeartRate() != null)
                        currentRecord.setHeartRate(request.getHeartRate());
                if (request.getTemperature() != null)
                        currentRecord.setTemperature(request.getTemperature());
                if (request.getBloodGroup() != null && !request.getBloodGroup().trim().isEmpty()) {
                        currentRecord.setBloodGroup(request.getBloodGroup());
                }

                // Update screening answers (only if provided)
                if (request.getAnswers() != null && !request.getAnswers().isEmpty()) {
                        List<HealthRecords.ScreeningResponse> currentResponses = currentRecord.getResponses();
                        if (currentResponses == null) {
                                currentResponses = new ArrayList<>();
                        }

                        for (Map.Entry<String, String> entry : request.getAnswers().entrySet()) {
                                Long questionId = Long.parseLong(entry.getKey());
                                String newAnswer = entry.getValue();

                                boolean found = false;
                                for (HealthRecords.ScreeningResponse response : currentResponses) {
                                        if (response.getQuestionId().equals(questionId)) {
                                                response.setAnswer(newAnswer);
                                                response.setAnsweredAt(LocalDate.now().toString());
                                                found = true;
                                                break;
                                        }
                                }

                                if (!found) {
                                        ScreeningQuestion question = screeningQuestionRepository.findById(questionId)
                                                        .orElseThrow(() -> new ResourceNotFoundException(
                                                                        "Question not found: " + questionId));

                                        currentResponses.add(HealthRecords.ScreeningResponse.builder()
                                                        .questionId(questionId)
                                                        .questionText(question.getQuestionText())
                                                        .questionCode(question.getCode())
                                                        .answer(newAnswer)
                                                        .answeredAt(LocalDate.now().toString())
                                                        .build());
                                }
                        }
                        currentRecord.setResponses(currentResponses);
                }

                if (request.getUpdatedByNurseId() != null) {
                        currentRecord.setRecordedByNurseId(request.getUpdatedByNurseId());
                }
                currentRecord.setLastScreeningDate(LocalDate.now());
                currentRecord.setUpdatedAt(LocalDate.now());

                if (request.getHealthStatus() != null && !request.getHealthStatus().trim().isEmpty()) {
                        student.setHealthStatus(request.getHealthStatus());
                        studentRepository.save(student);
                }

                HealthRecords saved = healthRecordsRepo.save(currentRecord);
                
                if (oldSnapshot != null) {
                        auditService.logUpdate("HealthRecord", String.valueOf(saved.getId()),
                                        oldSnapshot, saved, null);
                } else {
                        auditService.logCreate("HealthRecord", String.valueOf(saved.getId()), saved, null);
                        notifyParentOfScreening(student);
                }
                
                return saved;
        }

        @Transactional
        public void verifyScreening(Long studentId) {
                checkStudentAccess(studentId);
                Student student = studentRepository.findById(studentId)
                                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
                HealthRecords record = healthRecordsRepo.findByStudent(student)
                                .orElseThrow(() -> new ResourceNotFoundException("No active health record found for this student."));

                // Finalize current screening by moving to history
                archiveToHistory(record);
                
                // Notify parent via SMS that their child was screened
                notifyParentOfScreening(student);
                
                // We keep the current record's data but it's now officially "Archived" 
                // Any new update with a new session token will clear it as per existing logic.
                log.info("Screening for student {} verified and archived by manual trigger.", studentId);
        }

        /** Shallow copy of scalar fields for diff comparison. */
        private HealthRecords copyRecord(HealthRecords src) {
                return HealthRecords.builder()
                                .id(src.getId())
                                .height(src.getHeight())
                                .weight(src.getWeight())
                                .bloodPressure(src.getBloodPressure())
                                .heartRate(src.getHeartRate())
                                .temperature(src.getTemperature())
                                .bloodGroup(src.getBloodGroup())
                                .lastScreeningDate(src.getLastScreeningDate())
                                .recordedByNurseId(src.getRecordedByNurseId())
                                .build();
        }

        @Transactional
        public void archiveToHistory(HealthRecords currentRecord) {
                medicalHistoryRepo.save(MedicalHistory.builder()
                                .student(currentRecord.getStudent())
                                .height(currentRecord.getHeight())
                                .weight(currentRecord.getWeight())
                                .bloodPressure(currentRecord.getBloodPressure())
                                .heartRate(currentRecord.getHeartRate())
                                .temperature(currentRecord.getTemperature())
                                .bloodGroup(currentRecord.getBloodGroup())
                                .responses(currentRecord.getResponses())
                                .screeningDate(currentRecord.getLastScreeningDate())
                                .recordedByNurseId(currentRecord.getRecordedByNurseId())
                                .archivedAt(LocalDateTime.now())
                                .originalHealthRecordId(currentRecord.getId())
                                .build());
        }

        private ScreeningDataResponse.ResponseItem toResponseItem(HealthRecords.ScreeningResponse r) {
                return ScreeningDataResponse.ResponseItem.builder()
                                .questionId(r.getQuestionId())
                                .questionText(r.getQuestionText())
                                .questionCode(r.getQuestionCode())
                                .answer(r.getAnswer())
                                .answeredAt(r.getAnsweredAt())
                                .build();
        }

        private void notifyParentOfScreening(Student student) {
                if (student.getPhone() != null && !student.getPhone().trim().isEmpty()) {
                        String parentName = student.getParent_name() != null ? student.getParent_name() : "Parent";
                        String message = String.format(
                                        "Hello %s, your Kid %s got screened today on %s. You can check the Screening Report By going to chathracare.com For more information contact the nurse",
                                        parentName,
                                        student.getName(),
                                        LocalDate.now().toString());
                        // Using a background thread to prevent blocking the UI/request
                        new Thread(() -> {
                                try {
                                        twilioService.sendSms(student.getPhone(), message);
                                } catch (Exception e) {
                                        log.error("Failed to send SMS to {}: {}", student.getPhone(), e.getMessage());
                                }
                        }).start();
                } else {
                        log.warn("Cannot send SMS: Student {} has no phone number registered.", student.getName());
                }
        }
}