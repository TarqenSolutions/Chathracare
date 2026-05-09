package com.example.Nurse.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "active_sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActiveSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String sessionToken;

    @Column(nullable = false)
    private String userName;

    @Column(nullable = false)
    private String userEmail;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private SessionRole role;

    private Long nurseId;

    private Long studentId;

    private String studentSchoolId;

    @Column(nullable = false)
    private LocalDateTime loginTime;

    private LocalDateTime lastActivityTime;

    private String ipAddress;

    private String deviceDetails;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    public enum SessionRole {
        ADMIN,
        NURSE,
        STUDENT
    }

    @PrePersist
    protected void onCreate() {
        if (loginTime == null) {
            loginTime = LocalDateTime.now();
        }
        if (lastActivityTime == null) {
            lastActivityTime = LocalDateTime.now();
        }
    }
}
