package com.example.Nurse.service;

import com.example.Nurse.dto.SchoolDetailResponse;
import com.example.Nurse.dto.SchoolListResponse;
import com.example.Nurse.dto.SchoolStatisticsResponse;
import com.example.Nurse.dto.UpdateSchoolRequest;
import com.example.Nurse.entity.Nurse;
import com.example.Nurse.entity.School;
import com.example.Nurse.entity.Users;
import com.example.Nurse.exception.ConflictException;
import com.example.Nurse.exception.ResourceNotFoundException;
import com.example.Nurse.exception.SchoolDeletionException;
import com.example.Nurse.repository.EnrollmentRepository;
import com.example.Nurse.repository.SchoolRepository;
import com.example.Nurse.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SchoolManagementService {

    private final SchoolRepository schoolRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    /**
     * Returns a summary list of all schools.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<SchoolListResponse> getAllSchools() {
        log.info("Fetching all schools");
        return schoolRepository.findAll().stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());
    }

    /**
     * Returns detailed information about a single school.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public SchoolDetailResponse getSchoolById(Long id) {
        log.info("Fetching school id={}", id);
        School school = findSchoolOrThrow(id);
        return mapToDetailResponse(school);
    }


    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public SchoolDetailResponse updateSchoolDetails(Long id, UpdateSchoolRequest request,
            HttpServletRequest httpRequest) {
        log.info("Updating school id={}", id);
        School school = findSchoolOrThrow(id);
        School snapshot = School.builder()
                .id(school.getId()).name(school.getName()).address(school.getAddress())
                .principalName(school.getPrincipalName()).phoneNumber(school.getPhoneNumber())
                .govtRegId(school.getGovtRegId())
                .isScreeningUnlocked(school.isScreeningUnlocked())
                .build();

        if (request.getGovtRegId() != null && !request.getGovtRegId().equals(school.getGovtRegId())) {
            schoolRepository.findByGovtRegId(request.getGovtRegId())
                    .filter(existing -> !existing.getId().equals(id))
                    .ifPresent(duplicate -> {
                        throw new ConflictException(
                                "Government Registration ID '" + request.getGovtRegId() + "' is already in use");
                    });
            school.setGovtRegId(request.getGovtRegId());
        }

        Optional.ofNullable(request.getSchoolName()).ifPresent(school::setName);
        Optional.ofNullable(request.getAddress()).ifPresent(school::setAddress);
        Optional.ofNullable(request.getPrincipalName()).ifPresent(school::setPrincipalName);
        Optional.ofNullable(request.getPhoneNumber()).ifPresent(school::setPhoneNumber);
        Optional.ofNullable(request.getIsScreeningUnlocked()).ifPresent(school::setScreeningUnlocked);

        School updated = schoolRepository.save(school);
        log.info("School id={} updated successfully", id);
        auditService.logUpdate("School", String.valueOf(id), snapshot, updated, httpRequest);
        return mapToDetailResponse(updated);
    }

    /**
     * Deletes a school. Blocked if any active enrollments exist.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void deleteSchool(Long id, HttpServletRequest httpRequest) {
        log.info("Attempting to delete school id={}", id);
        School school = findSchoolOrThrow(id);

        long activeEnrollments = enrollmentRepository.countBySchoolAndIsActiveTrue(school);
        if (activeEnrollments > 0) {
            throw new SchoolDeletionException(
                    "Cannot delete school id=" + id + " — it has " + activeEnrollments + " active enrollment(s)");
        }

        auditService.logDelete("School", String.valueOf(id), school, httpRequest);
        schoolRepository.delete(school);
        log.info("School id={} deleted", id);
    }

    /**
     * Returns nurses assigned to a specific school.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<SchoolDetailResponse.AssignedNurse> getAssignedNurses(Long id) {
        log.info("Fetching assigned nurses for school id={}", id);
        School school = findSchoolOrThrow(id);
        return buildAssignedNurseList(school);
    }

    /**
     * Returns aggregate statistics across all schools.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public SchoolStatisticsResponse getSchoolStatistics() {
        log.info("Computing school statistics");
        List<School> schools = schoolRepository.findAll();

        int totalNurses = schools.stream()
                .mapToInt(s -> s.getNurses() != null ? s.getNurses().size() : 0)
                .sum();

        int totalActiveStudents = schools.stream()
                .mapToInt(s -> (int) enrollmentRepository.countBySchoolAndIsActiveTrue(s))
                .sum();

        return SchoolStatisticsResponse.builder()
                .totalSchools(schools.size())
                .totalNurses(totalNurses)
                .totalActiveStudents(totalActiveStudents)
                .build();
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private School findSchoolOrThrow(Long id) {
        return schoolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("School not found with id=" + id));
    }

    /**
     * Builds AssignedNurse list.
     * Uses existing findByNurseId per nurse (safe with your current
     * UserRepository).
     * See UserRepository.java for how to add a batch method to eliminate N+1 at
     * scale.
     */
    private List<SchoolDetailResponse.AssignedNurse> buildAssignedNurseList(School school) {
        Set<Nurse> nurses = school.getNurses();
        if (nurses == null || nurses.isEmpty()) {
            return Collections.emptyList();
        }
        return nurses.stream()
                .map(nurse -> {
                    Users user = userRepository.findByNurseId(nurse.getId()).orElse(null);
                    return toAssignedNurse(nurse, user);
                })
                .collect(Collectors.toList());
    }

    private SchoolDetailResponse.AssignedNurse toAssignedNurse(Nurse nurse, Users user) {
        return SchoolDetailResponse.AssignedNurse.builder()
                .nurseId(nurse.getId())
                .nurseName(nurse.getName())
                .email(user != null ? user.getEmail() : null)
                .isActive(user != null ? user.getIsActive() : null)
                .build();
    }

    private SchoolListResponse mapToListResponse(School school) {
        return SchoolListResponse.builder()
                .schoolId(school.getId())
                .schoolName(school.getName())
                .address(school.getAddress())
                .principalName(school.getPrincipalName())
                .phoneNumber(school.getPhoneNumber())
                .govtRegId(school.getGovtRegId())
                .nurseCount(school.getNurses() != null ? school.getNurses().size() : 0)
                .studentCount((int) enrollmentRepository.countBySchoolAndIsActiveTrue(school))
                .isScreeningUnlocked(school.isScreeningUnlocked())
                .build();
    }

    private SchoolDetailResponse mapToDetailResponse(School school) {
        return SchoolDetailResponse.builder()
                .schoolId(school.getId())
                .schoolName(school.getName())
                .address(school.getAddress())
                .principalName(school.getPrincipalName())
                .phoneNumber(school.getPhoneNumber())
                .govtRegId(school.getGovtRegId())
                .assignedNurses(buildAssignedNurseList(school))
                .totalStudents((int) enrollmentRepository.countBySchool(school))
                .activeEnrollments((int) enrollmentRepository.countBySchoolAndIsActiveTrue(school))
                .isScreeningUnlocked(school.isScreeningUnlocked())
                .build();
    }
}