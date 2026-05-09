package com.example.Nurse.service;

import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.Nurse.dto.StudentExistsRequest;
import com.example.Nurse.dto.StudentExistsResponse;
import com.example.Nurse.dto.StudentRegisterRequest;
import com.example.Nurse.entity.Enrollment;
import com.example.Nurse.entity.Nurse;
import com.example.Nurse.entity.School;
import com.example.Nurse.entity.Student;
import com.example.Nurse.repository.EnrollmentRepository;
import com.example.Nurse.repository.NurseRepository;
import com.example.Nurse.repository.SchoolRepository;
import com.example.Nurse.repository.StudentRepository;
import com.example.Nurse.security.JwtUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import com.example.Nurse.dto.StudentSearchRequest;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;
    private final SchoolRepository schoolRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final NurseRepository nurseRepository;
    private final JwtUtil jwtUtil;
    private final AuditService auditService;

    @Transactional
    public Student register(StudentRegisterRequest studentRegisterRequest, HttpServletRequest request) {
        checkNurseSchoolAccess(studentRegisterRequest.getSchoolId(), request);

        Nurse nurse = nurseRepository.findById(studentRegisterRequest.getNurseId())
                .orElseThrow(() -> new RuntimeException("Nurse Not Found"));
        School school = schoolRepository.findById(studentRegisterRequest.getSchoolId())
                .orElseThrow(() -> new RuntimeException("School not found"));

        boolean nurseAssigned = nurse.getSchools().stream()
                .anyMatch(s -> s.getId().equals(school.getId()));
        if (!nurseAssigned) {
            throw new RuntimeException("Nurse not assigned to this school");
        }

        // 5-feature check (Normalized)
        String trimmedName = studentRegisterRequest.getName() != null ? studentRegisterRequest.getName().trim() : "";
        String trimmedPhone = studentRegisterRequest.getPhone() != null ? studentRegisterRequest.getPhone().trim() : "";

        List<Student> matchingStudents = studentRepository.findMatchingStudents(
                trimmedName,
                trimmedPhone,
                studentRegisterRequest.getDob());

        if (!matchingStudents.isEmpty()) {
            Student existing = matchingStudents.get(0);

            // Removed phone hijacking block to support siblings sharing a number

            // Check if they are currently active/present in any school
            Optional<Enrollment> activeEnrollment = enrollmentRepository.findByStudentAndIsActiveTrue(existing);

            if (activeEnrollment.isPresent()) {
                Enrollment e = activeEnrollment.get();
                // Safe check: null or true means they are still present (Locked)
                boolean isCurrentlyPresent = e.getIsPresent() == null || e.getIsPresent();
                if (isCurrentlyPresent) {
                    throw new RuntimeException("TRANSFER FAILED: " + existing.getName()
                            + " is currently active and present in " + e.getSchool().getName()
                            + ". The source school must 'Release' the student before you can complete this transfer.");
                }
                // If they are explicitly NOT present, we can transfer
                transferEnrollment(existing, school);
            } else {
                // No active enrollment at all, just enroll them
                createEnrollment(existing, school);
            }

            // Safe Update: Update basic details ONLY if new data is provided (don't
            // overwrite with empty strings)
            if (StringUtils.hasText(studentRegisterRequest.getName()))
                existing.setName(studentRegisterRequest.getName());

            if (StringUtils.hasText(studentRegisterRequest.getPhone()))
                existing.setPhone(studentRegisterRequest.getPhone());

            if (StringUtils.hasText(studentRegisterRequest.getStudentClass()))
                existing.setStudentClass(studentRegisterRequest.getStudentClass());

            if (StringUtils.hasText(studentRegisterRequest.getSection()))
                existing.setSection(studentRegisterRequest.getSection());

            if (StringUtils.hasText(studentRegisterRequest.getParent_name()))
                existing.setParent_name(studentRegisterRequest.getParent_name());

            if (StringUtils.hasText(studentRegisterRequest.getAddress()))
                existing.setAddress(studentRegisterRequest.getAddress());

            studentRepository.save(existing);

            auditService.logUpdate("Student", String.valueOf(existing.getId()), existing, existing, request);
            return existing;
        }

        // Shared phone numbers (siblings) are allowed, so we no longer block creation
        // if phone exists.

        Student newStudent = Student.builder()
                .name(studentRegisterRequest.getName())
                .phone(studentRegisterRequest.getPhone())
                .dob(studentRegisterRequest.getDob())
                .bloodGroup(studentRegisterRequest.getBloodGroup())
                .parent_name(studentRegisterRequest.getParent_name())
                .address(studentRegisterRequest.getAddress())
                .studentClass(studentRegisterRequest.getStudentClass())
                .section(studentRegisterRequest.getSection())
                .gender(studentRegisterRequest.getGender())
                .build();

        studentRepository.save(newStudent);

        String studentSchoolId = "SCH-" + school.getId() + "-" + newStudent.getId();
        newStudent.setStudentSchoolId(studentSchoolId);
        studentRepository.save(newStudent);

        createEnrollment(newStudent, school);
        auditService.logCreate("Student", String.valueOf(newStudent.getId()), newStudent, request);
        return newStudent;
    }

    public Student getStudentById(Long studentId, HttpServletRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        enrollmentRepository.findByStudentAndIsActiveTrue(student)
                .ifPresent(e -> student.setSchoolName(e.getSchool().getName()));

        checkStudentAccess(student, request);

        return student;
    }

    /**
     * Search students with multiple filters and pagination.
     */
    public Page<Student> searchStudents(StudentSearchRequest request, HttpServletRequest httpRequest) {
        Specification<Student> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(request.getGlobalSearch())) {
                String term = "%" + request.getGlobalSearch().toLowerCase() + "%";
                Predicate nameMatch = cb.like(cb.lower(root.get("name")), term);
                Predicate idMatch = cb.like(cb.lower(root.get("studentSchoolId")), term);
                predicates.add(cb.or(nameMatch, idMatch));
            }

            if (StringUtils.hasText(request.getName())) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + request.getName().toLowerCase() + "%"));
            }

            if (StringUtils.hasText(request.getStudentId())) {
                predicates.add(cb.like(cb.lower(root.get("studentSchoolId")),
                        "%" + request.getStudentId().toLowerCase() + "%"));
            }

            if (StringUtils.hasText(request.getStudentClass())) {
                predicates.add(cb.equal(root.get("studentClass"), request.getStudentClass()));
            }

            if (StringUtils.hasText(request.getSection())) {
                predicates.add(cb.equal(root.get("section"), request.getSection()));
            }

            if (StringUtils.hasText(request.getGender())) {
                predicates.add(cb.equal(root.get("gender"), request.getGender()));
            }

            String token = extractToken(httpRequest);
            String role = jwtUtil.extractRole(token);

            if (request.getSchoolId() != null) {
                checkNurseSchoolAccess(request.getSchoolId(), httpRequest);

                Subquery<Long> subquery = query.subquery(Long.class);
                Root<Enrollment> enrollmentRoot = subquery.from(Enrollment.class);
                subquery.select(enrollmentRoot.get("student").get("id"))
                        .where(cb.and(
                                cb.equal(enrollmentRoot.get("school").get("id"), request.getSchoolId()),
                                cb.isTrue(enrollmentRoot.get("isActive"))));
                predicates.add(root.get("id").in(subquery));
            } else if (!"ADMIN".equals(role)) {
                // Non-admin "All Schools" case: restrict to assigned schools
                Set<Long> allowedSchools = jwtUtil.extractSchoolIds(token);
                if (allowedSchools != null && !allowedSchools.isEmpty()) {
                    Subquery<Long> subquery = query.subquery(Long.class);
                    Root<Enrollment> enrollmentRoot = subquery.from(Enrollment.class);
                    subquery.select(enrollmentRoot.get("student").get("id"))
                            .where(cb.and(
                                    enrollmentRoot.get("school").get("id").in(allowedSchools),
                                    cb.isTrue(enrollmentRoot.get("isActive"))));
                    predicates.add(root.get("id").in(subquery));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), Sort.by("name").ascending());
        Page<Student> page = studentRepository.findAll(spec, pageable);

        for (Student student : page.getContent()) {
            enrollmentRepository.findByStudentAndIsActiveTrue(student)
                    .ifPresent(e -> student.setSchoolName(e.getSchool().getName()));
        }

        return page;
    }

    public List<Student> getStudentsBySchool(Long schoolId, HttpServletRequest request) {
        String token = extractToken(request);
        String role = jwtUtil.extractRole(token);

        System.out.println("=== getStudentsBySchool ===");
        System.out.println("Requested school ID: " + schoolId);
        System.out.println("Role: " + role);

        if (!"ADMIN".equals(role)) {
            Set<Long> allowedSchools = jwtUtil.extractSchoolIds(token);
            System.out.println("Allowed schools: " + allowedSchools);
            System.out.println("Allowed schools null? " + (allowedSchools == null));
            System.out.println("Allowed schools empty? " + (allowedSchools != null && allowedSchools.isEmpty()));

            if (allowedSchools == null || !allowedSchools.contains(schoolId)) {
                System.out.println("ACCESS DENIED - Schools mismatch");
                throw new RuntimeException("Access denied: You don't have access to this school");
            }
        }

        System.out.println("ACCESS GRANTED - Fetching students");

        // This is the FIXED line — uses JOIN FETCH version
        List<Enrollment> enrollments = enrollmentRepository.findActiveEnrollmentsWithStudents(schoolId);

        System.out.println("Found " + enrollments.size() + " students");

        return enrollments.stream()
                .map(Enrollment::getStudent)
                .collect(Collectors.toList());
    }

    private void checkStudentAccess(Student student, HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);
        String role = jwtUtil.extractRole(token);

        System.out.println("=== StudentService.checkStudentAccess ===");
        System.out.println("Role: " + role);
        System.out.println("Student ID being accessed: " + student.getId());

        if ("ADMIN".equals(role)) {
            System.out.println("Access granted (ADMIN)");
            return;
        }

        if ("STUDENT".equals(role)) {
            Long studentIdFromToken = jwtUtil.extractStudentId(token);
            System.out.println("Student ID from token: " + studentIdFromToken);
            System.out.println(
                    "Match check: " + (studentIdFromToken != null && studentIdFromToken.equals(student.getId())));

            if (studentIdFromToken != null && studentIdFromToken.equals(student.getId())) {
                System.out.println("Access granted (Student accessing own record)");
                return;
            }
            throw new RuntimeException("Access denied: You can only view your own records");
        }

        Set<Long> allowedSchools = jwtUtil.extractSchoolIds(token);
        Optional<Enrollment> activeEnrollment = enrollmentRepository.findByStudentAndIsActiveTrue(student);

        boolean hasAccess = activeEnrollment.isPresent() &&
                allowedSchools != null &&
                allowedSchools.contains(activeEnrollment.get().getSchool().getId());

        if (!hasAccess) {
            throw new RuntimeException("Access denied: You don't have access to this student's records");
        }
    }

    private void checkNurseSchoolAccess(Long schoolId, HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);
        String role = jwtUtil.extractRole(token);

        if ("ADMIN".equals(role)) {
            return;
        }

        // Explicitly block students from performing staff actions like registration
        if ("STUDENT".equals(role)) {
            throw new RuntimeException("Access denied: Students are not authorized to perform this action");
        }

        // For NURSE role, check if they are assigned to this school
        Set<Long> allowedSchools = jwtUtil.extractSchoolIds(token);
        if (allowedSchools == null || !allowedSchools.contains(schoolId)) {
            throw new RuntimeException("Access denied: You are not authorized to register students for this school");
        }
    }

    private String extractToken(HttpServletRequest request) {
        System.out.println("=== extractToken ===");
        String authHeader = request.getHeader("Authorization");
        System.out.println("Authorization header: " + authHeader);

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            System.out.println("Token extracted successfully, length: " + token.length());
            return token;
        }
        System.out.println("ERROR: No authorization token provided");
        throw new RuntimeException("No authorization token provided");
    }

    public StudentExistsResponse checkExists(StudentExistsRequest request) {
        String trimmedName = request.getName() != null ? request.getName().trim() : "";
        String trimmedPhone = request.getPhone() != null ? request.getPhone().trim() : "";

        List<Student> matches = studentRepository.findMatchingStudents(
                trimmedName,
                trimmedPhone,
                request.getDob());

        if (matches.isEmpty()) {
            // Check for Phone Collision ONLY if a phone number was actually entered
            if (!trimmedPhone.isEmpty()) {
                List<Student> phoneMatches = studentRepository.findByPhone(trimmedPhone);
                if (!phoneMatches.isEmpty()) {
                    Student s = phoneMatches.get(0);
                    return StudentExistsResponse.builder()
                            .exists(false)
                            .collision(true)
                            .studentName(s.getName())
                            .message("Phone " + trimmedPhone + " is also used by " + s.getName()
                                    + ". If this is a sibling, you can proceed with registration.")
                            .build();
                }
            }
            return StudentExistsResponse.builder().exists(false).build();
        }

        Student student = matches.get(0);

        // Prioritize ACTIVE enrollment over historical ones
        Optional<Enrollment> currentEnrollment = enrollmentRepository.findByStudentAndIsActiveTrue(student);
        Enrollment enrollment = currentEnrollment
                .orElseGet(() -> enrollmentRepository.findTopByStudentOrderByStartDateDesc(student).orElse(null));

        boolean isActive = false;
        boolean isPresent = true; // Default to Locked for safety
        String schoolName = "N/A";

        if (enrollment != null) {
            isActive = enrollment.getIsActive() != null && enrollment.getIsActive();
            isPresent = enrollment.getIsPresent() == null || enrollment.getIsPresent();
            schoolName = enrollment.getSchool().getName();
        }

        // Available ONLY if NOT active OR NOT present
        boolean availableForTransfer = !isActive || !isPresent;

        System.out.println("[DEBUG] Student Transfer Check: " + student.getName());
        System.out.println(
                "isActive: " + isActive + ", isPresent: " + isPresent + " -> available: " + availableForTransfer);

        return StudentExistsResponse.builder()
                .exists(true)
                .studentId(student.getId())
                .studentName(student.getName())
                .isPresent(isPresent)
                .availableForTransfer(availableForTransfer)
                .currentSchoolName(schoolName)
                .message(availableForTransfer
                        ? "Student found and is available for transfer."
                        : "Student is currently locked at " + schoolName + ". They must be released first.")
                .build();
    }

    @Transactional
    public void deactivateStudent(Long studentId, HttpServletRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        enrollmentRepository.findByStudentAndIsActiveTrue(student)
                .ifPresent(enrollment -> {
                    enrollment.setIsPresent(false);
                    enrollment.setIsActive(false);
                    enrollment.setEndDate(LocalDate.now());
                    enrollmentRepository.save(enrollment);
                    auditService.logUpdate("Enrollment", String.valueOf(enrollment.getId()), "Deactivated/Released",
                            "isActive: false, isPresent: false", request);
                });
    }

    @Transactional
    public void adminTransferStudent(Long studentId, Long newSchoolId, HttpServletRequest request) {
        String token = extractToken(request);
        String role = jwtUtil.extractRole(token);
        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("Only Admins can perform direct transfers.");
        }

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found"));
        School school = schoolRepository.findById(newSchoolId)
                .orElseThrow(() -> new RuntimeException("School not found"));

        transferEnrollment(student, school);
        auditService.logUpdate("Student", String.valueOf(student.getId()), "Admin Direct Transfer",
                "New School: " + school.getName(), request);
    }

    public void transferEnrollment(Student student, School newSchool) {
        enrollmentRepository.findByStudentAndIsActiveTrue(student)
                .ifPresent(currentEnrollment -> {
                    if (currentEnrollment.getSchool().getId().equals(newSchool.getId())) {
                        return;
                    }
                    currentEnrollment.setIsActive(false);
                    currentEnrollment.setEndDate(LocalDate.now());
                    currentEnrollment.setIsPresent(false);
                    enrollmentRepository.save(currentEnrollment);
                });

        if (student.getStudentSchoolId() != null) {
            String studentSchoolId = "SCH-" + newSchool.getId() + "-" + student.getId();
            student.setStudentSchoolId(studentSchoolId);
            studentRepository.save(student);
        }

        createEnrollment(student, newSchool);
    }

    private void createEnrollment(Student student, School school) {
        Enrollment enrollment = Enrollment.builder()
                .student(student)
                .school(school)
                .startDate(LocalDate.now())
                .isActive(true)
                .isPresent(true)
                .build();

        enrollmentRepository.save(enrollment);
    }
}