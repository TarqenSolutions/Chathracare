package com.example.Nurse.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.Nurse.entity.AuditLog;
import com.example.Nurse.repository.AuditLogRepository;
import com.example.Nurse.security.JwtUtil;

import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;
    private final JwtUtil jwtUtil;

    @GetMapping
    public ResponseEntity<Page<AuditLog>> getLogs(
            HttpServletRequest request,
            @RequestParam(required = false) String performedBy,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String entity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        String token = extractToken(request);
        String callerRole = jwtUtil.extractRole(token);
        if (!"ADMIN".equals(callerRole)) {
            return ResponseEntity.status(403).build();
        }

        LocalDateTime fromDt = (from != null) ? from.atStartOfDay() : null;
        LocalDateTime toDt   = (to   != null) ? to.atTime(LocalTime.MAX) : null;

        Specification<AuditLog> spec = buildSpec(performedBy, role, entity, fromDt, toDt);
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("performedAt").descending());

        return ResponseEntity.ok(auditLogRepository.findAll(spec, pageable));
    }

    private Specification<AuditLog> buildSpec(
            String performedBy, String role, String entity,
            LocalDateTime from, LocalDateTime to) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (performedBy != null && !performedBy.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("performedBy")),
                        "%" + performedBy.toLowerCase() + "%"));
            }
            if (role != null && !role.isBlank()) {
                predicates.add(cb.equal(root.get("performedRole"), role));
            }
            if (entity != null && !entity.isBlank()) {
                predicates.add(cb.equal(root.get("entityName"), entity));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("performedAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("performedAt"), to));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        throw new RuntimeException("No authorization token provided");
    }
}

