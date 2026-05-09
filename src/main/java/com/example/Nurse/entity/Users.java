package com.example.Nurse.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Index;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users", indexes = {
    @Index(name = "idx_users_email", columnList = "email_id", unique = true),
    @Index(name = "idx_users_nurse", columnList = "nurse_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Users {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Column(name = "email_id", unique = true, nullable = false)
    private String email;
    @Column(name = "email", nullable = true)
    private String emailLegacy;
    @Column(nullable = false)
    private String password;
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Role role;
    @Column(name = "nurse_id")
    private Long nurseId;
    @Column(name = "school_id", nullable = true)
    private Long schoolId;
    @Column(name = "is_Active")
    private Boolean isActive;
    @Column(name = "phone_number")
    private String phoneNumber;
    @Column(name = "Created_at")
    private LocalDateTime createdAt;

    // Settings & Preferences
    @Column(name = "language", length = 20)
    private String language = "English";
    @Column(name = "theme", length = 20)
    private String theme = "System";
    @Column(name = "notification_preferences", length = 255)
    private String notificationPreferences = "Email,SMS,Push";
    @Column(name = "mfa_enabled")
    private Boolean mfaEnabled = true;
    @Column(name = "biometric_enabled")
    private Boolean biometricEnabled = false;

    public enum Role {
        ADMIN,
        NURSE
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailLegacy = email;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (emailLegacy == null && email != null) {
            emailLegacy = email;
        }
    }
}
