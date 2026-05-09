package com.example.Nurse.entity;

import java.time.LocalDateTime;
import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_entity_id",    columnList = "entity_id"),
        @Index(name = "idx_audit_performed_at", columnList = "performed_at"),
        @Index(name = "idx_audit_performed_by", columnList = "performed_by"),
        @Index(name = "idx_audit_performed_role", columnList = "performed_role"),
        @Index(name = "idx_audit_entity_name",  columnList = "entity_name")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entity_name", nullable = false, columnDefinition = "varchar(100)")
    private String entityName;

    @Column(name = "entity_id", columnDefinition = "varchar(100)")
    private String entityId;

    @Column(name = "action", nullable = false, columnDefinition = "varchar(20)")
    private String action; // CREATE, UPDATE, DELETE

    // JSONB: stores only changed fields as { "fieldName": { "old": "x", "new": "y" } }
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "changed_fields", columnDefinition = "jsonb")
    private Map<String, Map<String, String>> changedFields;

    @Column(name = "performed_by", columnDefinition = "varchar(150)")
    private String performedBy;

    @Column(name = "performed_role", columnDefinition = "varchar(50)")
    private String performedRole;

    @Column(name = "performed_at", nullable = false)
    private LocalDateTime performedAt;

    @Column(name = "ip_address", columnDefinition = "varchar(60)")
    private String ipAddress;
}
