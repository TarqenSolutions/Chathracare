package com.example.Nurse.service;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.example.Nurse.entity.AuditLog;
import com.example.Nurse.repository.AuditLogRepository;
import com.example.Nurse.security.JwtUtil;
import com.example.Nurse.util.FieldDiffUtil;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final JwtUtil jwtUtil;

    /**
     * Log a CREATE action asynchronously.
     */
    @Async("auditLogExecutor")
    public void logCreate(String entityName, String entityId, Object newObj, HttpServletRequest request) {
        try {
            Map<String, Map<String, String>> fields = FieldDiffUtil.snapshot(newObj, true);
            save(entityName, entityId, "CREATE", fields, request);
        } catch (Exception ex) {
            log.error("[AUDIT] Failed to log CREATE for {} id={}: {}", entityName, entityId, ex.getMessage());
        }
    }

    /**
     * Log an UPDATE action asynchronously — only stores changed fields.
     */
    @Async("auditLogExecutor")
    public void logUpdate(String entityName, String entityId, Object oldObj, Object newObj,
            HttpServletRequest request) {
        try {
            Map<String, Map<String, String>> fields = oldObj == null
                    ? FieldDiffUtil.snapshot(newObj, true)
                    : FieldDiffUtil.diff(oldObj, newObj);
            if (fields.isEmpty()) return; // nothing actually changed
            save(entityName, entityId, "UPDATE", fields, request);
        } catch (Exception ex) {
            log.error("[AUDIT] Failed to log UPDATE for {} id={}: {}", entityName, entityId, ex.getMessage());
        }
    }

    /**
     * Log a simple field-level UPDATE when only one field changes (e.g. isActive toggle).
     */
    @Async("auditLogExecutor")
    public void logFieldChange(String entityName, String entityId, String fieldName,
            String oldValue, String newValue, HttpServletRequest request) {
        try {
            Map<String, Map<String, String>> fields = new java.util.HashMap<>();
            Map<String, String> diff = new java.util.HashMap<>();
            diff.put("old", oldValue);
            diff.put("new", newValue);
            fields.put(fieldName, diff);
            save(entityName, entityId, "UPDATE", fields, request);
        } catch (Exception ex) {
            log.error("[AUDIT] Failed to log field change for {} id={}: {}", entityName, entityId, ex.getMessage());
        }
    }

    /**
     * Log a DELETE action asynchronously.
     */
    @Async("auditLogExecutor")
    public void logDelete(String entityName, String entityId, Object deletedObj, HttpServletRequest request) {
        try {
            Map<String, Map<String, String>> fields = FieldDiffUtil.snapshot(deletedObj, false);
            save(entityName, entityId, "DELETE", fields, request);
        } catch (Exception ex) {
            log.error("[AUDIT] Failed to log DELETE for {} id={}: {}", entityName, entityId, ex.getMessage());
        }
    }

    // ── internal ──────────────────────────────────────────────────────────────

    private void save(String entityName, String entityId, String action,
            Map<String, Map<String, String>> changedFields, HttpServletRequest request) {

        String username = resolveUsername(request);
        String role     = resolveRole(request);
        String ip       = resolveIp(request);

        AuditLog log = AuditLog.builder()
                .entityName(entityName)
                .entityId(entityId)
                .action(action)
                .changedFields(changedFields)
                .performedBy(username)
                .performedRole(role)
                .performedAt(LocalDateTime.now())
                .ipAddress(ip)
                .build();

        auditLogRepository.save(log);
    }

    private String resolveUsername(HttpServletRequest request) {
        try {
            String token = extractToken(request);
            if (token != null) return jwtUtil.extractEmail(token);
        } catch (Exception ignored) {}
        return "unknown";
    }

    private String resolveRole(HttpServletRequest request) {
        try {
            String token = extractToken(request);
            if (token != null) {
                String role = jwtUtil.extractRole(token);
                return role != null ? role : "UNKNOWN";
            }
        } catch (Exception ignored) {}
        return "UNKNOWN";
    }

    private String extractToken(HttpServletRequest request) {
        if (request == null) return null;
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) return header.substring(7);
        return null;
    }

    private String resolveIp(HttpServletRequest request) {
        if (request == null) return "unknown";
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank() && !"unknown".equalsIgnoreCase(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        String ip = request.getRemoteAddr();
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) return "127.0.0.1";
        return ip != null ? ip : "unknown";
    }
}
