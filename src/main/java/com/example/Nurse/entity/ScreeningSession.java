package com.example.Nurse.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "screening_sessions", indexes = {
    @Index(name = "idx_session_school", columnList = "school_id"),
    @Index(name = "idx_session_nurse", columnList = "nurse_id"),
    @Index(name = "idx_session_active", columnList = "is_active")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ScreeningSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_token", unique = true, nullable = false)
    private String sessionToken;

    @Column(name = "session_code", unique = true, nullable = false)
    private String sessionCode;

    @ManyToOne
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Column(name = "class_filter")
    private String classFilter;

    @Column(name = "section_filter")
    private String sectionFilter;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "nurse_id", nullable = false)
    private Long nurseId;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
